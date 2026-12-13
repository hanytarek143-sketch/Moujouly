package com.example

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppointmentStatus
import com.example.data.local.PaymentMethod
import com.example.data.local.PaymentStatus
import com.example.data.local.RozetDatabase
import com.example.data.local.ServiceCategory
import com.example.data.preferences.InMemoryProfessionStore
import com.example.data.repository.FreshVisitSubmission
import com.example.data.repository.RozetRepository
import com.example.ui.RozetViewModel
import com.example.ui.components.StudioTab
import com.example.ui.components.filterClientsForSearch
import com.example.ui.theme.RozetTheme
import com.example.util.PersianFormatters
import com.example.util.PrivatePhotoStorage
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `read persian app name from resources`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("موژولی", appName)
    }

    @Test
    fun `offline privacy and android auto backup hardening excludes cloud backup and internet`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. Auto Backup must be disabled in manifest so private Room DB and photos never silently sync to cloud
        val allowBackup = (context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0
        assertFalse("android:allowBackup must be false for private salon records", allowBackup)

        // 2. App is strictly offline-first (zero INTERNET permission requested)
        @Suppress("DEPRECATION")
        val pkgInfo = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val permissions = pkgInfo.requestedPermissions?.toList().orEmpty()
        assertFalse("Offline salon app must not request INTERNET permission", "android.permission.INTERNET" in permissions)

        // 3. Both XML backup rules resources must exist and load cleanly
        context.resources.getXml(R.xml.backup_rules).use { parser ->
            var sawDatabaseExclude = false
            var sawFileExclude = false
            while (parser.next() != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "exclude") {
                    when (parser.getAttributeValue(null, "domain")) {
                        "database" -> sawDatabaseExclude = true
                        "file" -> sawFileExclude = true
                    }
                }
            }
            assertTrue("backup_rules.xml must exclude database", sawDatabaseExclude)
            assertTrue("backup_rules.xml must exclude file", sawFileExclude)
        }

        context.resources.getXml(R.xml.data_extraction_rules).use { parser ->
            var databaseExcludeCount = 0
            var fileExcludeCount = 0
            while (parser.next() != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "exclude") {
                    when (parser.getAttributeValue(null, "domain")) {
                        "database" -> databaseExcludeCount++
                        "file" -> fileExcludeCount++
                    }
                }
            }
            assertTrue("data_extraction_rules.xml must exclude database in cloud-backup & device-transfer", databaseExcludeCount >= 2)
            assertTrue("data_extraction_rules.xml must exclude file in cloud-backup & device-transfer", fileExcludeCount >= 2)
        }
    }

    @Test
    fun `recording new visit appends without overwriting prior history and keeps deposit on its received date`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = RozetDatabase.createIsolatedDemoInstance(context)
        try {
            val repo = RozetRepository(db.rozetDao())
            repo.seedDemoDataIfEmpty()

            val todayKey = PersianFormatters.todayDateKey()
            val todayAppointments = repo.observeAppointmentsForDate(todayKey).first()
            assertTrue("Expected seeded demo today appointments", todayAppointments.isNotEmpty())

            val niloofarAppt = todayAppointments.first { it.client.fullName == "نیلوفر کریمی" }
            val beforeDetail = repo.observeClientDetail(niloofarAppt.client.id).first()!!
            assertEquals(2, beforeDetail.visits.size)

            val submission = FreshVisitSubmission(
                submissionKey = "robolectric-idempotent-key-1",
                clientId = niloofarAppt.client.id,
                appointmentId = niloofarAppt.appointment.id,
                serviceCategory = ServiceCategory.NAIL,
                serviceTitle = "ترمیم لمینت + فرنچ مرواریدی جدید",
                nailShape = "بادامی متوسط",
                nailBaseMaterial = "رابر بیس هلویی ۱۲",
                nailDesignCode = "فرنچ مرواریدی",
                photoRef = null,
                totalPrice = 700_000L,
                paidToday = 500_000L,
                paymentMethod = PaymentMethod.CARD_POS,
                paymentNote = "تسویه پس از کسر بیعانه"
            )

            // Double submit with same key must not duplicate visits or payments
            val firstId = repo.recordVisitAndPayment(submission)
            val secondId = repo.recordVisitAndPayment(submission)
            assertEquals(firstId, secondId)

            val afterDetail = repo.observeClientDetail(niloofarAppt.client.id).first()!!
            assertEquals(3, afterDetail.visits.size)
            val newestVisit = afterDetail.visits.first { it.id == firstId }
            assertEquals(200_000L, newestVisit.depositApplied)
            assertEquals(700_000L, newestVisit.paidAmount)

            val updatedAppts = repo.observeAppointmentsForDate(todayKey).first()
            val updatedNiloofar = updatedAppts.first { it.appointment.id == niloofarAppt.appointment.id }
            assertEquals(AppointmentStatus.COMPLETED, updatedNiloofar.appointment.status)
            assertEquals(firstId, updatedNiloofar.appointment.depositAppliedVisitId)
        } finally {
            db.close()
        }
    }

    @Test
    fun `all day salon flow with 105 clients duplicate names next week reschedule photo settlement and restart persistence`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "mojoli_105_client_restart_test.db"
        context.deleteDatabase(dbName)

        val privatePhotosDir = File(context.filesDir, "private_visit_photos").apply { mkdirs() }
        val photoFile = File(privatePhotosDir, "sara_restart_proof.jpg")
        val photoBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0x11, 0x22, 0x33, 0xFF.toByte(), 0xD9.toByte())
        photoFile.writeBytes(photoBytes)

        var targetClientId: Long
        var appointmentId: Long
        var visitId: Long

        // === SESSION 1: Seed 105 clients, search duplicate names, book +7, reschedule +9, record visit + photo, settle ===
        val dbSession1 = Room.databaseBuilder(context, RozetDatabase::class.java, dbName)
            .addMigrations(RozetDatabase.MIGRATION_1_2, RozetDatabase.MIGRATION_2_3, RozetDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()
        try {
            val repo1 = RozetRepository(dbSession1.rozetDao())

            // Insert 105 realistic clients including 3 duplicate names ("سارا محمدی")
            for (i in 1..102) {
                val phoneSuffix = i.toString().padStart(4, '0')
                repo1.addClient(
                    fullName = "مشتری نمونه $i",
                    phone = PersianFormatters.toPersianDigits("0912100$phoneSuffix"),
                    preferredStyle = "سلیقه شماره $i",
                    nailShape = "بادامی",
                    formulaNotes = "",
                    hairFormulaNotes = "",
                    allergyNote = "",
                    isVip = i % 10 == 0
                )
            }
            val sara1Id = repo1.addClient(
                fullName = "سارا محمدی",
                phone = "۰۹۱۲۰۰۰۰۰۴۱",
                preferredStyle = "فرنچ نود کوتاه",
                nailShape = "مربعی نرم",
                formulaNotes = "",
                hairFormulaNotes = "",
                allergyNote = "",
                isVip = false
            )
            val sara2Id = repo1.addClient(
                fullName = "سارا محمدی",
                phone = "۰۹۱۲۰۰۰۰۰۴۲",
                preferredStyle = "کروم مرواریدی بادامی",
                nailShape = "بادامی متوسط",
                formulaNotes = "بیس هلویی ۱۲",
                hairFormulaNotes = "",
                allergyNote = "",
                isVip = true
            )
            val sara3Id = repo1.addClient(
                fullName = "سارا محمدی",
                phone = "۰۹۱۲۰۰۰۰۰۴۳",
                preferredStyle = "رنگساژ کاراملی",
                nailShape = "",
                formulaNotes = "",
                hairFormulaNotes = "۷.۱ دودی",
                allergyNote = "",
                isVip = false
            )

            val allClients = repo1.allClients.first()
            assertEquals(105, allClients.size)

            // Search by Arabic-letter variant finds all 3 distinct "سارا محمدی" entries
            val allSaras = filterClientsForSearch(allClients, "سارا محمدي")
            assertEquals(3, allSaras.size)
            assertEquals(setOf(sara1Id, sara2Id, sara3Id), allSaras.map { it.id }.toSet())

            // Search by BOTH English digits AND Persian digits finds the EXACT target client
            val foundByEnglishPhone = filterClientsForSearch(allClients, "09120000042")
            assertEquals(1, foundByEnglishPhone.size)
            assertEquals(sara2Id, foundByEnglishPhone.first().id)

            val foundByPersianPhone = filterClientsForSearch(allClients, "۰۹۱۲۰۰۰۰۰۴۲")
            assertEquals(1, foundByPersianPhone.size)
            assertEquals(sara2Id, foundByPersianPhone.first().id)
            targetClientId = foundByPersianPhone.first().id

            // Book appointment for NEXT WEEK (+7) with custom Persian time & 200,000 deposit
            val nextWeekKey = PersianFormatters.offsetDateKey(7)
            val nextWeekJalali = PersianFormatters.jalaliDateWithYear(7)
            val normalizedTime1 = PersianFormatters.normalizeTimeSlotOrNull("۱۶:۱۵")!!
            appointmentId = repo1.addAppointment(
                clientId = targetClientId,
                dateKey = nextWeekKey,
                jalaliDateLabel = nextWeekJalali,
                timeSlot = normalizedTime1,
                serviceCategory = ServiceCategory.NAIL,
                serviceTitle = "ترمیم لمینت + کروم مرواریدی",
                estimatedPrice = 800_000L,
                depositAmount = 200_000L,
                depositMethod = PaymentMethod.CARD_TRANSFER,
                note = "رزرو هفتهٔ بعد"
            )

            // Reschedule THAT appointment in-place to +9 at 18:45 (must NOT duplicate appointment or deposit!)
            val movedDateKey = PersianFormatters.offsetDateKey(9)
            val movedJalali = PersianFormatters.jalaliDateWithYear(9)
            val normalizedTime2 = PersianFormatters.normalizeTimeSlotOrNull("۱۸:۴۵")!!
            repo1.rescheduleAppointment(
                appointmentId = appointmentId,
                newDateKey = movedDateKey,
                newJalaliDateLabel = movedJalali,
                newTimeSlot = normalizedTime2,
                newNote = "جابه‌جایی به دو روز بعد"
            )
            assertEquals(1, repo1.allAppointments.first().size)
            assertEquals(1, repo1.paymentsWithClients.first().size)
            assertEquals(movedDateKey, repo1.allAppointments.first().first().dateKey)
            assertEquals("18:45", repo1.allAppointments.first().first().timeSlot)

            // Record visit bound to rescheduled appointment with real private photo + partial payment (300k today)
            visitId = repo1.recordVisitAndPayment(
                FreshVisitSubmission(
                    submissionKey = "sara2-restart-visit-1",
                    clientId = targetClientId,
                    appointmentId = appointmentId,
                    serviceCategory = ServiceCategory.NAIL,
                    serviceTitle = "ترمیم لمینت + کروم مرواریدی",
                    nailShape = "بادامی متوسط",
                    nailBaseMaterial = "بیس هلویی ۱۲",
                    nailDesignCode = "کروم مرواریدی",
                    photoRef = photoFile.absolutePath,
                    totalPrice = 800_000L,
                    paidToday = 300_000L,
                    paymentMethod = PaymentMethod.CARD_POS,
                    paymentNote = "پیش‌پرداخت پایانی"
                )
            )

            // Verify deposit applied once (200k + 300k = 500k paid, 300k remaining)
            val midDetail = repo1.observeClientDetail(targetClientId).first()!!
            assertEquals(300_000L, midDetail.unpaidBalance)
            assertEquals(500_000L, midDetail.totalSpent)

            // Settle remaining 300,000 balance
            repo1.settleVisitBalance(
                visitId = visitId,
                additionalAmount = 300_000L,
                method = PaymentMethod.CARD_TRANSFER
            )
        } finally {
            dbSession1.close()
        }

        // === SESSION 2 (Simulated App Restart): Reopen real Room DB from disk & recreate ViewModel ===
        val dbSession2 = Room.databaseBuilder(context, RozetDatabase::class.java, dbName)
            .addMigrations(RozetDatabase.MIGRATION_1_2, RozetDatabase.MIGRATION_2_3, RozetDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()
        try {
            val repo2 = RozetRepository(dbSession2.rozetDao())
            val vm2 = RozetViewModel(
                realRepository = repo2,
                professionStore = InMemoryProfessionStore(initialCompleted = true),
                createIsolatedDemoDb = { error("Not needed") }
            )
            assertNotNull(vm2)

            // 1. All 105 clients persisted cleanly
            assertEquals(105, repo2.allClients.first().size)

            // 2. Exact target client profile, visit, settled balance & private photo persisted across restart
            val persistedDetail = repo2.observeClientDetail(targetClientId).first()!!
            assertEquals("سارا محمدی", persistedDetail.client.fullName)
            assertEquals("۰۹۱۲۰۰۰۰۰۴۲", persistedDetail.client.phone)
            assertEquals(1, persistedDetail.visits.size)
            assertEquals(0L, persistedDetail.unpaidBalance)
            assertEquals(800_000L, persistedDetail.totalSpent)

            val persistedVisit = persistedDetail.visits.first()
            assertEquals(visitId, persistedVisit.id)
            assertEquals(200_000L, persistedVisit.depositApplied)
            assertEquals(800_000L, persistedVisit.paidAmount)
            assertEquals(PaymentStatus.PAID, persistedVisit.paymentStatus)

            // 3. Private photo still resolves and reads exact bytes from app-private filesDir
            val resolvedPhoto = PrivatePhotoStorage.resolvePrivateFileOrNull(persistedVisit.photoRef)
            assertNotNull("Private photo must remain readable after app restart", resolvedPhoto)
            assertArrayEquals(photoBytes, resolvedPhoto!!.readBytes())

            // 4. Strictly 1 appointment (completed, rescheduled date preserved, zero duplicates) & 3 payments summing to 800k
            assertEquals(1, persistedDetail.appointments.size)
            val persistedAppt = persistedDetail.appointments.first()
            assertEquals(appointmentId, persistedAppt.id)
            assertEquals(AppointmentStatus.COMPLETED, persistedAppt.status)
            assertEquals(visitId, persistedAppt.linkedVisitId)
            assertEquals(visitId, persistedAppt.depositAppliedVisitId)
            assertEquals("18:45", persistedAppt.timeSlot)

            assertEquals(3, persistedDetail.payments.size)
            assertEquals(800_000L, persistedDetail.payments.sumOf { it.amount })
        } finally {
            dbSession2.close()
            photoFile.delete()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `rtl horizontal swipe syncs bottom dock preserves state blocks swipe when menu open and works with today calendar`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = RozetDatabase.createIsolatedDemoInstance(context)
        try {
            val repo = RozetRepository(db.rozetDao())
            runBlocking { repo.seedDemoDataIfEmpty() }
            val vm = RozetViewModel(
                realRepository = repo,
                createIsolatedDemoDb = { RozetDatabase.createIsolatedDemoInstance(context) },
                professionStore = InMemoryProfessionStore(initialCompleted = true)
            )

            composeTestRule.setContent {
                RozetTheme {
                    RozetStudioApp(viewModel = vm)
                }
            }
            composeTestRule.waitForIdle()

            // 1. Starts on Today tab
            assertEquals(StudioTab.TODAY, vm.selectedTab.value)
            composeTestRule.onNodeWithTag("main_tabs_horizontal_pager").assertIsDisplayed()

            // 2. RTL natural swipe: page 1 (Clients) sits to the left of page 0 (Today), so dragging left->right brings Clients in
            composeTestRule.onNodeWithTag("main_tabs_horizontal_pager").performTouchInput {
                swipeRight(startX = width * 0.25f, endX = width * 0.85f)
            }
            composeTestRule.waitForIdle()
            assertEquals(StudioTab.CLIENTS, vm.selectedTab.value)

            // 3. Swipe again to Finance (page 2)
            composeTestRule.onNodeWithTag("main_tabs_horizontal_pager").performTouchInput {
                swipeRight(startX = width * 0.25f, endX = width * 0.85f)
            }
            composeTestRule.waitForIdle()
            assertEquals(StudioTab.FINANCE, vm.selectedTab.value)

            // 4. Open Quick Action Menu -> swipe MUST NOT change tab while menu is open
            composeTestRule.onNodeWithTag("quick_action_orb").performClick()
            composeTestRule.waitForIdle()
            assertTrue(vm.isQuickMenuOpen.value)
            assertFalse(vm.isMainTabSwipeEnabled.value)
            composeTestRule.onNodeWithTag("main_tabs_horizontal_pager").performTouchInput {
                swipeLeft(startX = width * 0.80f, endX = width * 0.20f)
            }
            composeTestRule.waitForIdle()
            assertEquals(StudioTab.FINANCE, vm.selectedTab.value)

            // Dismiss menu and tap Today in bottom dock -> returns cleanly to Today
            composeTestRule.onNodeWithTag("nav_tab_today").performClick()
            composeTestRule.waitForIdle()
            assertEquals(StudioTab.TODAY, vm.selectedTab.value)
            assertFalse(vm.isQuickMenuOpen.value)

            // 5. Open Today's Jalali calendar, navigate to next month, pick day 15, verify date updates, then quick-return to Today
            val initialTodayKey = vm.todayDateKey.value
            val initialParts = PersianFormatters.jalaliPartsFromDateKey(initialTodayKey)!!
            val nextMonth = if (initialParts.second == 12) 1 else initialParts.second + 1
            val nextYear = if (initialParts.second == 12) initialParts.first + 1 else initialParts.first
            val expectedPickedKey = PersianFormatters.dateKeyFromJalali(nextYear, nextMonth, 15)

            composeTestRule.onNodeWithTag("day_toggle_calendar").performClick()
            composeTestRule.waitForIdle()
            assertTrue(vm.isCalendarSheetOpen.value)
            assertFalse(vm.isMainTabSwipeEnabled.value)

            composeTestRule.onNodeWithTag("jalali_next_month").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("jalali_day_${nextYear}_${nextMonth}_15").performClick()
            composeTestRule.waitForIdle()

            assertFalse(vm.isCalendarSheetOpen.value)
            assertEquals(expectedPickedKey, vm.selectedDateKey.value)

            // Quick return to Today via Today toggle pill
            composeTestRule.onNodeWithTag("day_toggle_today").performClick()
            composeTestRule.waitForIdle()
            assertEquals(initialTodayKey, vm.selectedDateKey.value)
        } finally {
            db.close()
        }
    }
}
