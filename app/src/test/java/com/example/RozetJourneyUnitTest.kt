package com.example

import com.example.data.local.AppointmentEntity
import com.example.data.local.AppointmentStatus
import com.example.data.local.ClientEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentMethod
import com.example.data.local.PaymentStatus
import com.example.data.local.RozetDao
import com.example.data.local.ServiceCatalog
import com.example.data.local.ServiceCategory
import com.example.data.local.VisitEntity
import com.example.data.preferences.InMemoryProfessionStore
import com.example.data.repository.FreshVisitSubmission
import com.example.data.repository.RozetRepository
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.ui.AppStage
import com.example.ui.ClientFilter
import com.example.ui.RozetViewModel
import com.example.ui.ScheduleFilter
import com.example.ui.StudioSheet
import com.example.ui.components.StudioTab
import com.example.ui.components.extractTechnicalChipsForVisit
import com.example.ui.components.filterClientsForSearch
import com.example.ui.screens.findOpenAppointmentsForFreshVisit
import com.example.ui.screens.hasFreshVisitDraft
import com.example.ui.screens.resolveActiveAppointmentForFreshVisit
import com.example.ui.screens.resolveInitialServiceCategory
import com.example.ui.theme.MojoliThemePreset
import com.example.util.PersianFormatters
import com.example.util.PrivatePhotoStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Comprehensive JVM verification of Rozet Studio's real repository + real RozetDao transactions:
 * 1. Real Studio Ledger starts strictly clean (0 demo records) and stays isolated from Demo Mode.
 * 2. Cash-basis deposit accounting: deposit received 2 days ago appears ONLY under 2 days ago,
 *    never re-counted as revenue on visit day, and deducts from visit balance strictly ONCE.
 * 3. Same-day deposit + visit completion adds up cleanly without double counting.
 * 4. Hair Color shared profile with prior deposit + paidToday = 0 adds 0 to visit-day revenue.
 * 5. Deposit exceeding total visit price clamps remaining balance to 0 (PAID) cleanly.
 * 6. No-history client, walk-in without appointment, rapid triple-tap idempotency, and private photo persistence.
 */
class RozetJourneyUnitTest {

    @Test
    fun realLedger_startsEmpty_and_neverPollutedByOptionalDemoMode() = runBlocking {
        val realDao = InMemoryRozetDao()
        val realRepo = RozetRepository(realDao)

        // Real ledger must start completely clean (NO auto-seeded demo data!)
        assertEquals(0, realRepo.allClients.first().size)
        assertEquals(0, realRepo.allAppointments.first().size)
        assertEquals(0, realRepo.allVisits.first().size)
        assertEquals(0, realRepo.paymentsWithClients.first().size)

        // Enter isolated Demo Mode (separate DAO/DB) and seed demo data
        val demoDao = InMemoryRozetDao()
        val demoRepo = RozetRepository(demoDao)
        demoRepo.seedDemoDataIfEmpty()
        assertTrue(demoRepo.allClients.first().isNotEmpty())
        assertTrue(demoRepo.allAppointments.first().isNotEmpty())

        // Real ledger MUST still remain 100% untouched
        assertEquals(0, realRepo.allClients.first().size)
        assertEquals(0, realRepo.allAppointments.first().size)
        assertEquals(0, realRepo.allVisits.first().size)
        assertEquals(0, realRepo.paymentsWithClients.first().size)

        // User adds a real client -> exists ONLY in real ledger, never mixed with demo clients
        val realClientId = realRepo.addClient(
            fullName = "مریم احمدی",
            phone = "۰۹۱۲۱۱۱۲۲۳۳",
            preferredStyle = "لمینت نود",
            nailShape = "بادامی",
            formulaNotes = "بیس شیری",
            hairFormulaNotes = "",
            allergyNote = "",
            isVip = false
        )
        assertEquals(1, realRepo.allClients.first().size)
        assertEquals(realClientId, realRepo.allClients.first().first().id)
        assertEquals("مریم احمدی", realRepo.allClients.first().first().fullName)
    }

    @Test
    fun depositReceivedOnEarlierDate_loggedOnReceiptDate_and_notDoubleCountedOnVisitDay() = runBlocking {
        val dao = InMemoryRozetDao()
        val repo = RozetRepository(dao)
        repo.seedDemoDataIfEmpty()

        val todayKey = PersianFormatters.todayDateKey()
        val twoDaysAgoKey = PersianFormatters.offsetDateKey(-2)

        // Before completing Niloofar's visit:
        // - Today's revenue = 580,000 (Mahsa) + 250,000 (Negar's deposit received TODAY for tomorrow) = 830,000
        // - Niloofar's 200,000 deposit was received 2 DAYS AGO -> must be under twoDaysAgoKey, NOT todayKey!
        val paymentsBefore = repo.paymentsWithClients.first()
        val todayRevenueBefore = paymentsBefore.filter { it.payment.dateKey == todayKey }.sumOf { it.payment.amount }
        val twoDaysAgoRevenueBefore = paymentsBefore.filter { it.payment.dateKey == twoDaysAgoKey }.sumOf { it.payment.amount }
        assertEquals(830_000L, todayRevenueBefore)
        assertEquals(200_000L, twoDaysAgoRevenueBefore)

        val niloofarAppt = repo.observeAppointmentsForDate(todayKey).first()
            .first { it.client.fullName == "نیلوفر کریمی" }
        assertEquals(200_000L, niloofarAppt.appointment.depositAmount)
        assertEquals(twoDaysAgoKey, niloofarAppt.appointment.depositReceivedDateKey)
        assertNotNull(niloofarAppt.lastSameServiceVisit)

        val priorVisitIds = repo.observeClientDetail(niloofarAppt.client.id).first()!!.visits.map { it.id }.toSet()
        assertEquals(2, priorVisitIds.size)

        // Record Niloofar's Nail visit today: total 700,000, prior deposit 200,000 deducted once, paidToday 500,000
        val newVisitId = repo.recordVisitAndPayment(
            FreshVisitSubmission(
                submissionKey = "nail-cash-basis-1",
                clientId = niloofarAppt.client.id,
                appointmentId = niloofarAppt.appointment.id,
                serviceCategory = ServiceCategory.NAIL,
                serviceTitle = "ترمیم لمینت + فرنچ مرواریدی",
                nailShape = "بادامی متوسط",
                nailBaseMaterial = "رابر بیس هلویی ۱۲ + لمینت",
                nailDesignCode = "فرنچ سفید صدفی + کروم مرواریدی",
                photoRef = null,
                totalPrice = 700_000L,
                paidToday = 500_000L,
                paymentMethod = PaymentMethod.CARD_POS
            )
        )

        val paymentsAfter = repo.paymentsWithClients.first()
        val todayRevenueAfter = paymentsAfter.filter { it.payment.dateKey == todayKey }.sumOf { it.payment.amount }
        val twoDaysAgoRevenueAfter = paymentsAfter.filter { it.payment.dateKey == twoDaysAgoKey }.sumOf { it.payment.amount }

        // CRITICAL CHECK: Today's revenue must increase by STRICTLY 500,000 (NOT 700,000)!
        assertEquals(todayRevenueBefore + 500_000L, todayRevenueAfter)
        // Original 200,000 deposit MUST remain on twoDaysAgoKey untouched!
        assertEquals(200_000L, twoDaysAgoRevenueAfter)

        val afterDetail = repo.observeClientDetail(niloofarAppt.client.id).first()!!
        assertEquals(3, afterDetail.visits.size)
        assertTrue(afterDetail.visits.map { it.id }.containsAll(priorVisitIds))

        val createdVisit = afterDetail.visits.first { it.id == newVisitId }
        assertEquals(200_000L, createdVisit.depositApplied)
        assertEquals(700_000L, createdVisit.paidAmount)
        assertEquals(PaymentStatus.PAID, createdVisit.paymentStatus)
        assertNull(createdVisit.photoRef)

        // Both the original deposit (linked to newVisitId on twoDaysAgoKey) and today's 500k payment exist cleanly
        val linkedPayments = afterDetail.payments.filter { it.visitId == newVisitId }
        assertEquals(2, linkedPayments.size)
        val depositPayment = linkedPayments.first { it.isDeposit }
        val visitDayPayment = linkedPayments.first { !it.isDeposit }
        assertEquals(200_000L, depositPayment.amount)
        assertEquals(twoDaysAgoKey, depositPayment.dateKey)
        assertEquals(500_000L, visitDayPayment.amount)
        assertEquals(todayKey, visitDayPayment.dateKey)

        // Re-submitting for the same appointment even with a DIFFERENT submissionKey must NOT duplicate anything
        val retryId = repo.recordVisitAndPayment(
            FreshVisitSubmission(
                submissionKey = "nail-cash-basis-retry-different-key",
                clientId = niloofarAppt.client.id,
                appointmentId = niloofarAppt.appointment.id,
                serviceCategory = ServiceCategory.NAIL,
                serviceTitle = "ترمیم لمینت + فرنچ مرواریدی",
                totalPrice = 700_000L,
                paidToday = 500_000L,
                paymentMethod = PaymentMethod.CARD_POS
            )
        )
        assertEquals(newVisitId, retryId)
        assertEquals(3, repo.observeClientDetail(niloofarAppt.client.id).first()!!.visits.size)
        assertEquals(todayRevenueAfter, repo.paymentsWithClients.first().filter { it.payment.dateKey == todayKey }.sumOf { it.payment.amount })
    }

    @Test
    fun sameDayDeposit_and_visitPayment_sumAccuratelyWithoutDoubleCounting() = runBlocking {
        val dao = InMemoryRozetDao()
        val repo = RozetRepository(dao)

        val todayKey = PersianFormatters.todayDateKey()
        val todayJalali = PersianFormatters.jalaliDateWithYear(0)
        val clientId = repo.addClient(
            fullName = "پریسا نادری",
            phone = "۰۹۱۲۹۹۹۸۸۷۷",
            preferredStyle = "ژلیش هلویی",
            nailShape = "بیضی",
            formulaNotes = "",
            hairFormulaNotes = "",
            allergyNote = "",
            isVip = false
        )

        // Book today's appointment with 150,000 deposit received TODAY
        val apptId = repo.addAppointment(
            clientId = clientId,
            dateKey = todayKey,
            jalaliDateLabel = todayJalali,
            timeSlot = "14:00",
            serviceCategory = ServiceCategory.NAIL,
            serviceTitle = "ترمیم ناخن",
            estimatedPrice = 600_000L,
            depositAmount = 150_000L,
            depositMethod = PaymentMethod.CARD_TRANSFER,
            note = "",
            depositReceivedDateKey = todayKey,
            depositReceivedJalaliLabel = todayJalali
        )

        // Immediately after booking, today's cash ledger shows 150,000
        assertEquals(
            150_000L,
            repo.paymentsWithClients.first().filter { it.payment.dateKey == todayKey }.sumOf { it.payment.amount }
        )

        // Complete the visit later today with remaining 450,000
        val visitId = repo.recordVisitAndPayment(
            FreshVisitSubmission(
                submissionKey = "same-day-deposit-1",
                clientId = clientId,
                appointmentId = apptId,
                serviceCategory = ServiceCategory.NAIL,
                serviceTitle = "ترمیم ناخن",
                totalPrice = 600_000L,
                paidToday = 450_000L,
                paymentMethod = PaymentMethod.CARD_POS
            )
        )

        // Today's total cash collected = 150,000 + 450,000 = 600,000 (no double-counting!)
        val todayPayments = repo.paymentsWithClients.first().filter { it.payment.dateKey == todayKey }
        assertEquals(2, todayPayments.size)
        assertEquals(600_000L, todayPayments.sumOf { it.payment.amount })
        val visit = repo.observeClientDetail(clientId).first()!!.visits.first { it.id == visitId }
        assertEquals(150_000L, visit.depositApplied)
        assertEquals(600_000L, visit.paidAmount)
        assertEquals(PaymentStatus.PAID, visit.paymentStatus)
    }

    @Test
    fun hairColor_priorDepositYesterday_and_zeroPaidToday_addsZeroToTodayRevenue() = runBlocking {
        val dao = InMemoryRozetDao()
        val repo = RozetRepository(dao)
        repo.seedDemoDataIfEmpty()

        val todayKey = PersianFormatters.todayDateKey()
        val yesterdayKey = PersianFormatters.offsetDateKey(-1)

        val todayRevenueBefore = repo.paymentsWithClients.first()
            .filter { it.payment.dateKey == todayKey }
            .sumOf { it.payment.amount }
        val yesterdayRevenueBefore = repo.paymentsWithClients.first()
            .filter { it.payment.dateKey == yesterdayKey }
            .sumOf { it.payment.amount }
        assertEquals(300_000L, yesterdayRevenueBefore)

        val taranehHairAppt = repo.observeAppointmentsForDate(todayKey).first()
            .first { it.client.fullName == "ترانه شریفی" }
        assertEquals(ServiceCategory.HAIR_COLOR, taranehHairAppt.appointment.serviceCategory)
        assertEquals(yesterdayKey, taranehHairAppt.appointment.depositReceivedDateKey)

        val detailBefore = repo.observeClientDetail(taranehHairAppt.client.id).first()!!
        val lastNail = detailBefore.latestCompletedVisitFor(ServiceCategory.NAIL)
        val lastHair = detailBefore.latestCompletedVisitFor(ServiceCategory.HAIR_COLOR)
        assertNotNull(lastNail)
        assertNotNull(lastHair)
        assertTrue(lastHair!!.hairColorFormula.contains("۷.۱"))

        // Record Hair Color visit with paidToday = 0 (no default full payment)
        val hairVisitId = repo.recordVisitAndPayment(
            FreshVisitSubmission(
                submissionKey = "hair-zero-paid-today",
                clientId = taranehHairAppt.client.id,
                appointmentId = taranehHairAppt.appointment.id,
                serviceCategory = ServiceCategory.HAIR_COLOR,
                serviceTitle = "ریشه‌گیری و رنگساژ کاراملی + پلکس",
                hairColorFormula = lastHair.hairColorFormula,
                hairOxidantRatio = lastHair.hairOxidantRatio,
                hairProcessingMinutes = lastHair.hairProcessingMinutes,
                hairCareNote = lastHair.hairCareNote,
                photoRef = null,
                totalPrice = 1_550_000L,
                paidToday = 0L,
                paymentMethod = PaymentMethod.CARD_POS
            )
        )

        // Today's revenue must remain unchanged (0 added today); yesterday's 300k stays on yesterdayKey
        assertEquals(
            todayRevenueBefore,
            repo.paymentsWithClients.first().filter { it.payment.dateKey == todayKey }.sumOf { it.payment.amount }
        )
        assertEquals(
            300_000L,
            repo.paymentsWithClients.first().filter { it.payment.dateKey == yesterdayKey }.sumOf { it.payment.amount }
        )

        val detailAfter = repo.observeClientDetail(taranehHairAppt.client.id).first()!!
        val newHair = detailAfter.visits.first { it.id == hairVisitId }
        assertEquals(300_000L, newHair.depositApplied)
        assertEquals(300_000L, newHair.paidAmount)
        assertEquals(PaymentStatus.PARTIAL, newHair.paymentStatus)
        assertEquals(1_250_000L, newHair.totalPrice - newHair.paidAmount)

        // Pending deposits should no longer include Taraneh's completed appointment
        assertTrue(repo.pendingDeposits.first().none { it.appointment.id == taranehHairAppt.appointment.id })
    }

    @Test
    fun depositExceedingTotalPrice_marksPaidCleanly_and_neverCreatesDuplicateLedgerRow() = runBlocking {
        val dao = InMemoryRozetDao()
        val repo = RozetRepository(dao)

        val threeDaysAgoKey = PersianFormatters.offsetDateKey(-3)
        val threeDaysAgoJalali = PersianFormatters.jalaliDateWithYear(-3)
        val todayKey = PersianFormatters.todayDateKey()
        val todayJalali = PersianFormatters.jalaliDateWithYear(0)

        val clientId = repo.addClient(
            fullName = "الناز کریمی",
            phone = "۰۹۱۳۴۴۴۵۵۶۶",
            preferredStyle = "ژلیش ساده",
            nailShape = "کوتاه",
            formulaNotes = "",
            hairFormulaNotes = "",
            allergyNote = "",
            isVip = false
        )

        val apptId = repo.addAppointment(
            clientId = clientId,
            dateKey = todayKey,
            jalaliDateLabel = todayJalali,
            timeSlot = "16:00",
            serviceCategory = ServiceCategory.NAIL,
            serviceTitle = "ژلیش کوتاه",
            estimatedPrice = 300_000L,
            depositAmount = 400_000L, // Deposit larger than actual final service price
            depositMethod = PaymentMethod.CARD_TRANSFER,
            note = "",
            depositReceivedDateKey = threeDaysAgoKey,
            depositReceivedJalaliLabel = threeDaysAgoJalali
        )

        val visitId = repo.recordVisitAndPayment(
            FreshVisitSubmission(
                submissionKey = "deposit-exceeds-price-1",
                clientId = clientId,
                appointmentId = apptId,
                serviceCategory = ServiceCategory.NAIL,
                serviceTitle = "ژلیش ساده",
                totalPrice = 300_000L,
                paidToday = 0L,
                paymentMethod = PaymentMethod.CARD_POS
            )
        )

        val detail = repo.observeClientDetail(clientId).first()!!
        val visit = detail.visits.first { it.id == visitId }
        assertEquals(PaymentStatus.PAID, visit.paymentStatus)
        assertEquals(0L, detail.unpaidBalance)
        // Strictly 1 payment row exists (the original deposit on threeDaysAgoKey)
        assertEquals(1, detail.payments.size)
        assertEquals(threeDaysAgoKey, detail.payments.first().dateKey)
        assertEquals(0L, repo.paymentsWithClients.first().filter { it.payment.dateKey == todayKey }.sumOf { it.payment.amount })
    }

    @Test
    fun noPriorHistory_walkInWithoutAppointment_rapidTripleTap_and_privatePhotoPersistence() = runBlocking {
        val dao = InMemoryRozetDao()
        val repo = RozetRepository(dao)
        repo.seedDemoDataIfEmpty()

        val sara = repo.allClients.first().first { it.fullName == "سارا محمودی" }
        val saraBefore = repo.observeClientDetail(sara.id).first()!!
        assertEquals(0, saraBefore.visits.size)
        assertNull(saraBefore.latestCompletedVisitFor(ServiceCategory.NAIL))

        val tempPrivatePhoto = File.createTempFile("rozet_private_test_", ".jpg").apply {
            writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()))
            deleteOnExit()
        }

        val saraSubmission = FreshVisitSubmission(
            submissionKey = "sara-first-visit-key",
            clientId = sara.id,
            appointmentId = null, // Walk-in without appointment
            serviceCategory = ServiceCategory.NAIL,
            serviceTitle = "مانیکور روسی و لمینت طبیعی",
            nailShape = "مربعی نرم",
            nailBaseMaterial = "لمینت شفاف",
            photoRef = tempPrivatePhoto.absolutePath,
            totalPrice = 520_000L,
            paidToday = 520_000L,
            paymentMethod = PaymentMethod.CARD_TRANSFER
        )

        // Rapid triple-tap with identical submissionKey produces strictly 1 visit & 1 payment
        val id1 = repo.recordVisitAndPayment(saraSubmission)
        val id2 = repo.recordVisitAndPayment(saraSubmission)
        val id3 = repo.recordVisitAndPayment(saraSubmission)
        assertEquals(id1, id2)
        assertEquals(id2, id3)

        val saraAfter = repo.observeClientDetail(sara.id).first()!!
        assertEquals(1, saraAfter.visits.size)
        assertEquals(1, saraAfter.payments.size)

        // Private photo persists cleanly across restarts
        val storedRef = saraAfter.visits.first().photoRef
        assertTrue(PrivatePhotoStorage.isPrivateStoredPath(storedRef))
        val resolvedFile = PrivatePhotoStorage.resolvePrivateFileOrNull(storedRef)
        assertNotNull(resolvedFile)
        assertEquals(tempPrivatePhoto.absolutePath, resolvedFile!!.absolutePath)
    }

    @Test
    fun crossServiceVisit_neverConsumesOtherServiceDepositOrAppointment() = runBlocking {
        val dao = InMemoryRozetDao()
        val repo = RozetRepository(dao)

        val todayKey = PersianFormatters.todayDateKey()
        val todayJalali = PersianFormatters.jalaliDateWithYear(0)
        val clientId = repo.addClient(
            fullName = "مهشید رضایی",
            phone = "۰۹۱۲۵۵۵۶۶۷۷",
            preferredStyle = "ترمیم ناخن و رنگ مو",
            nailShape = "بادامی",
            formulaNotes = "",
            hairFormulaNotes = "",
            allergyNote = "",
            isVip = false
        )

        // Client books a NAIL appointment with 200,000 deposit
        val nailApptId = repo.addAppointment(
            clientId = clientId,
            dateKey = todayKey,
            jalaliDateLabel = todayJalali,
            timeSlot = "11:00",
            serviceCategory = ServiceCategory.NAIL,
            serviceTitle = "ترمیم لمینت",
            estimatedPrice = 650_000L,
            depositAmount = 200_000L,
            depositMethod = PaymentMethod.CARD_TRANSFER,
            note = "",
            depositReceivedDateKey = todayKey,
            depositReceivedJalaliLabel = todayJalali
        )

        // Immediately, both clientSummaries and observeClientDetail consistently show 200,000 paid
        assertEquals(200_000L, repo.clientSummaries.first().first { it.client.id == clientId }.totalSpent)
        assertEquals(200_000L, repo.observeClientDetail(clientId).first()!!.totalSpent)

        // Now record a HAIR_COLOR visit while passing nailApptId -> must NOT consume the NAIL deposit or close nailApptId
        val hairVisitId = repo.recordVisitAndPayment(
            FreshVisitSubmission(
                submissionKey = "cross-service-hair-1",
                clientId = clientId,
                appointmentId = nailApptId,
                serviceCategory = ServiceCategory.HAIR_COLOR,
                serviceTitle = "رنگساژ کاراملی",
                totalPrice = 900_000L,
                paidToday = 900_000L,
                paymentMethod = PaymentMethod.CARD_POS
            )
        )

        val detailMid = repo.observeClientDetail(clientId).first()!!
        val hairVisit = detailMid.visits.first { it.id == hairVisitId }
        assertNull(hairVisit.appointmentId)
        assertEquals(0L, hairVisit.depositApplied)
        assertEquals(900_000L, hairVisit.paidAmount)

        val nailApptStillOpen = dao.getAppointmentById(nailApptId)!!
        assertEquals(AppointmentStatus.SCHEDULED, nailApptStillOpen.status)
        assertNull(nailApptStillOpen.linkedVisitId)
        assertNull(nailApptStillOpen.depositAppliedVisitId)

        // Later record the matching NAIL visit -> deposit applies strictly ONCE
        val nailVisitId = repo.recordVisitAndPayment(
            FreshVisitSubmission(
                submissionKey = "cross-service-nail-1",
                clientId = clientId,
                appointmentId = nailApptId,
                serviceCategory = ServiceCategory.NAIL,
                serviceTitle = "ترمیم لمینت",
                totalPrice = 650_000L,
                paidToday = 450_000L,
                paymentMethod = PaymentMethod.CARD_POS
            )
        )

        val detailAfter = repo.observeClientDetail(clientId).first()!!
        val nailVisit = detailAfter.visits.first { it.id == nailVisitId }
        assertEquals(nailApptId, nailVisit.appointmentId)
        assertEquals(200_000L, nailVisit.depositApplied)
        assertEquals(650_000L, nailVisit.paidAmount)
        // Total cash collected = 200k deposit + 900k hair + 450k nail balance = 1,550,000 (consistent everywhere!)
        assertEquals(1_550_000L, detailAfter.totalSpent)
        assertEquals(1_550_000L, repo.clientSummaries.first().first { it.client.id == clientId }.totalSpent)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun viewModel_doubleTapGuards_preventDuplicateClientAppointmentVisitAndSettlement() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val dao = InMemoryRozetDao()
            val repo = RozetRepository(dao)
            val vm = RozetViewModel(
                realRepository = repo,
                createIsolatedDemoDb = { error("Not needed in this test") }
            )

            // 1. Double-tap saveNewClient -> strictly 1 client created
            vm.openNewClientSheet()
            vm.saveNewClient("نگین بهرامی", "۰۹۱۲۳۳۳۴۴۵۵", "فرنچ", "بادامی", "", "", "", false)
            vm.saveNewClient("نگین بهرامی", "۰۹۱۲۳۳۳۴۴۵۵", "فرنچ", "بادامی", "", "", "", false)
            advanceUntilIdle()
            assertEquals(1, repo.allClients.first().size)
            val clientId = repo.allClients.first().first().id

            // 2. Double-tap saveAppointment with deposit -> strictly 1 appointment & 1 deposit payment
            vm.openNewAppointmentSheet(clientId)
            vm.saveAppointment(clientId, 0, "15:30", ServiceCategory.NAIL, "ترمیم لمینت", 700_000L, 150_000L, PaymentMethod.CARD_TRANSFER, "")
            vm.saveAppointment(clientId, 0, "15:30", ServiceCategory.NAIL, "ترمیم لمینت", 700_000L, 150_000L, PaymentMethod.CARD_TRANSFER, "")
            advanceUntilIdle()
            assertEquals(1, repo.allAppointments.first().size)
            assertEquals(1, repo.paymentsWithClients.first().size)
            assertEquals(150_000L, repo.paymentsWithClients.first().first().payment.amount)
            val apptId = repo.allAppointments.first().first().id

            // 3. Double-tap submitFreshVisit (leaving 350,000 unpaid balance) -> strictly 1 visit
            val submission = FreshVisitSubmission(
                submissionKey = "vm-double-tap-visit",
                clientId = clientId,
                appointmentId = apptId,
                serviceCategory = ServiceCategory.NAIL,
                serviceTitle = "ترمیم لمینت",
                totalPrice = 700_000L,
                paidToday = 200_000L,
                paymentMethod = PaymentMethod.CARD_POS
            )
            vm.openFreshVisitWorkspace(clientId = clientId)
            vm.submitFreshVisit(submission)
            vm.submitFreshVisit(submission)
            advanceUntilIdle()
            assertEquals(1, repo.allVisits.first().size)
            assertEquals(2, repo.paymentsWithClients.first().size) // 150k deposit + 200k today
            val visitId = repo.allVisits.first().first().id

            // 4. Double-tap settleBalance -> strictly 1 settlement payment of 350,000
            vm.settleBalance(visitId, 350_000L, PaymentMethod.CARD_POS)
            vm.settleBalance(visitId, 350_000L, PaymentMethod.CARD_POS)
            advanceUntilIdle()
            assertEquals(3, repo.paymentsWithClients.first().size)
            assertEquals(700_000L, repo.paymentsWithClients.first().sumOf { it.payment.amount })
            assertEquals(PaymentStatus.PAID, repo.allVisits.first().first().paymentStatus)
            assertTrue(vm.settlingVisitIds.value.isEmpty())
        } finally {
            Dispatchers.resetMain()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun viewModel_saveErrors_preserveOpenForms_and_allowCleanRetry() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val dao = InMemoryRozetDao()
            val repo = RozetRepository(dao)
            val vm = RozetViewModel(
                realRepository = repo,
                createIsolatedDemoDb = { error("Not needed in this test") }
            )

            // 1. Client save error keeps NewClient sheet open and allows retry
            vm.openNewClientSheet()
            dao.failNextInsertClient = true
            vm.saveNewClient("آیدا رحیمی", "۰۹۱۲۷۷۷۸۸۹۹", "نود", "بیضی", "", "", "", false)
            advanceUntilIdle()
            assertEquals(StudioSheet.NewClient, vm.activeSheet.value)
            assertFalse(vm.isSavingClient.value)
            assertNotNull(vm.snackbarMessage.value)
            assertEquals(0, repo.allClients.first().size)

            // Retry succeeds cleanly
            vm.saveNewClient("آیدا رحیمی", "۰۹۱۲۷۷۷۸۸۹۹", "نود", "بیضی", "", "", "", false)
            advanceUntilIdle()
            assertEquals(StudioSheet.None, vm.activeSheet.value)
            assertEquals(1, repo.allClients.first().size)
            val clientId = repo.allClients.first().first().id

            // 2. Appointment save error keeps NewAppointment sheet open and allows retry
            vm.openNewAppointmentSheet(clientId)
            dao.failNextInsertAppointment = true
            vm.saveAppointment(clientId, 0, "17:00", ServiceCategory.NAIL, "ژلیش", 450_000L, 100_000L, PaymentMethod.CARD_TRANSFER, "")
            advanceUntilIdle()
            assertTrue(vm.activeSheet.value is StudioSheet.NewAppointment)
            assertFalse(vm.isSavingAppointment.value)
            assertEquals(0, repo.allAppointments.first().size)
            assertEquals(0, repo.paymentsWithClients.first().size)

            // Retry succeeds cleanly
            vm.saveAppointment(clientId, 0, "17:00", ServiceCategory.NAIL, "ژلیش", 450_000L, 100_000L, PaymentMethod.CARD_TRANSFER, "")
            advanceUntilIdle()
            assertEquals(StudioSheet.None, vm.activeSheet.value)
            assertEquals(1, repo.allAppointments.first().size)

            // 3. Visit save error keeps FreshVisit workspace open (no lost form) and allows retry with same key
            vm.openFreshVisitWorkspace(clientId = clientId)
            val workspaceStage = vm.appStage.value as AppStage.FreshVisit
            val submission = FreshVisitSubmission(
                submissionKey = workspaceStage.workspace.submissionKey,
                clientId = clientId,
                appointmentId = null,
                serviceCategory = ServiceCategory.NAIL,
                serviceTitle = "ژلیش ساده",
                totalPrice = 450_000L,
                paidToday = 450_000L,
                paymentMethod = PaymentMethod.CARD_POS
            )
            dao.failNextInsertVisit = true
            vm.submitFreshVisit(submission)
            advanceUntilIdle()
            assertTrue(vm.appStage.value is AppStage.FreshVisit)
            assertFalse(vm.isSubmittingVisit.value)
            assertEquals(0, repo.allVisits.first().size)

            // Retry with the exact same submissionKey succeeds
            vm.submitFreshVisit(submission)
            advanceUntilIdle()
            assertTrue(vm.appStage.value is AppStage.ClientProfile)
            assertEquals(1, repo.allVisits.first().size)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun phase2_firstLaunchOnboarding_lashOnly_persistsAndExcludesNailAndHairFromCreation() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val dao = InMemoryRozetDao()
            val repo = RozetRepository(dao)
            val store = InMemoryProfessionStore(
                initialCompleted = false,
                initialServices = emptyList()
            )
            val vm = RozetViewModel(
                realRepository = repo,
                professionStore = store,
                createIsolatedDemoDb = { error("Not needed in this test") }
            )

            // First launch shows onboarding until saved
            assertFalse(vm.hasCompletedProfessionSetup.value)

            // Specialist selects ONLY Lash Extensions
            vm.saveSelectedServices(listOf(ServiceCategory.LASH), fromOnboarding = true)
            assertTrue(vm.hasCompletedProfessionSetup.value)
            assertEquals(listOf(ServiceCategory.LASH), vm.enabledServices.value)
            assertEquals(listOf(ServiceCategory.LASH), store.loadConfig().enabledServices)
            assertTrue(store.loadConfig().hasCompletedSetup)

            // Attempting to save an empty list must be rejected and preserve LASH
            vm.saveSelectedServices(emptyList(), fromOnboarding = false)
            assertEquals(listOf(ServiceCategory.LASH), vm.enabledServices.value)

            // Add a client and open Fresh Visit workspace (even if NAIL is passed, it must clamp strictly to LASH)
            val clientId = repo.addClient(
                fullName = "درسا محمدی",
                phone = "۰۹۱۲۸۸۸۷۷۶۶",
                preferredStyle = "مگاوالیوم گربه‌ای",
                nailShape = "",
                formulaNotes = "",
                hairFormulaNotes = "",
                allergyNote = "چسب بدون بخار",
                isVip = true
            )
            vm.openFreshVisitWorkspace(clientId = clientId, serviceCategory = ServiceCategory.NAIL)
            val stage = vm.appStage.value as AppStage.FreshVisit
            assertEquals(ServiceCategory.LASH, stage.workspace.initialServiceCategory)

            // Header summary & presets for LASH must contain zero Nail or Hair Color terms
            val summary = ServiceCatalog.headerSummary(vm.enabledServices.value)
            assertTrue(summary.contains("مژه"))
            assertFalse(summary.contains("ناخن"))
            assertFalse(summary.contains("رنگ مو"))
            val lashPresets = ServiceCatalog.presetsFor(ServiceCategory.LASH)
            assertTrue(lashPresets.isNotEmpty())
            assertTrue(lashPresets.none { it.contains("ناخن") || it.contains("رنگ مو") || it.contains("مانیکور") })
            advanceUntilIdle()
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun phase2_lashExtensionAndOtherSpecialties_persistFullSpecsAndExtractChipsCleanly() = runBlocking {
        val dao = InMemoryRozetDao()
        val repo = RozetRepository(dao)

        val clientId = repo.addClient(
            fullName = "هستی فرهادی",
            phone = "۰۹۱۲۲۲۲۳۳۴۴",
            preferredStyle = "اکستنشن اسپایکی گربه‌ای",
            nailShape = "",
            formulaNotes = "",
            hairFormulaNotes = "",
            allergyNote = "چشم حساس",
            isVip = false
        )

        val refillDateKey = PersianFormatters.offsetDateKey(21)
        val refillJalali = PersianFormatters.jalaliDateWithYear(21)

        val lashVisitId = repo.recordVisitAndPayment(
            FreshVisitSubmission(
                submissionKey = "lash-visit-1",
                clientId = clientId,
                appointmentId = null,
                serviceCategory = ServiceCategory.LASH,
                serviceTitle = "اکستنشن اسپایکی",
                lashEyeMap = "گربه‌ای (۸-۱۰-۱۲-۱۳-۱۱)",
                lashStyleTechnique = "اسپایکی",
                lashCurlThickness = "فر CC • ضخامت ۰.۰۷",
                lashAdhesiveNote = "چسب کم‌بخار مگا، بدون قرمزی",
                nextRefillJalaliLabel = refillJalali,
                nextRefillDateKey = refillDateKey,
                photoRef = null,
                totalPrice = 850_000L,
                paidToday = 850_000L,
                paymentMethod = PaymentMethod.CARD_POS
            )
        )

        val browVisitId = repo.recordVisitAndPayment(
            FreshVisitSubmission(
                submissionKey = "brow-visit-1",
                clientId = clientId,
                appointmentId = null,
                serviceCategory = ServiceCategory.BROW,
                serviceTitle = "لیفت و لمینت ابرو",
                specialtyPrimarySpec = "لیفت ابرو طبیعی • ۱۰ دقیقه",
                specialtySecondarySpec = "تینت قهوه‌ای متوسط",
                specialtyCareNote = "۲۴ ساعت خیس نشود",
                totalPrice = 420_000L,
                paidToday = 420_000L,
                paymentMethod = PaymentMethod.CARD_TRANSFER
            )
        )

        val skincareVisitId = repo.recordVisitAndPayment(
            FreshVisitSubmission(
                submissionKey = "skincare-visit-1",
                clientId = clientId,
                appointmentId = null,
                serviceCategory = ServiceCategory.SKINCARE,
                serviceTitle = "فیشیال آبرسانی عمیق",
                specialtyPrimarySpec = "پوست مختلط و دهیدراته",
                specialtySecondarySpec = "سرم هیالورونیک + LED آبی",
                specialtyCareNote = "ضدآفتاب بی‌رنگ و شستشو با فوم ملایم",
                nextRefillJalaliLabel = refillJalali,
                nextRefillDateKey = refillDateKey,
                totalPrice = 980_000L,
                paidToday = 500_000L,
                paymentMethod = PaymentMethod.CARD_POS
            )
        )

        val detail = repo.observeClientDetail(clientId).first()!!
        assertEquals(3, detail.visits.size)

        // Lash reference lookup & persisted technical fields
        val latestLash = detail.latestCompletedVisitFor(ServiceCategory.LASH)
        assertNotNull(latestLash)
        assertEquals(lashVisitId, latestLash!!.id)
        assertEquals("گربه‌ای (۸-۱۰-۱۲-۱۳-۱۱)", latestLash.lashEyeMap)
        assertEquals("اسپایکی", latestLash.lashStyleTechnique)
        assertEquals("فر CC • ضخامت ۰.۰۷", latestLash.lashCurlThickness)
        assertEquals("چسب کم‌بخار مگا، بدون قرمزی", latestLash.lashAdhesiveNote)
        assertEquals(refillJalali, latestLash.nextRefillJalaliLabel)
        assertEquals(refillDateKey, latestLash.nextRefillDateKey)

        val lashChips = extractTechnicalChipsForVisit(latestLash)
        assertTrue(lashChips.any { it.contains("گربه‌ای") })
        assertTrue(lashChips.any { it.contains("اسپایکی") })
        assertTrue(lashChips.any { it.contains("فر CC") })
        assertTrue(lashChips.any { it.contains("موعد ترمیم") })

        // Brow & Skincare chips extracted cleanly without mixing categories
        val browVisit = detail.visits.first { it.id == browVisitId }
        val browChips = extractTechnicalChipsForVisit(browVisit)
        assertTrue(browChips.any { it.contains("لیفت ابرو") })
        assertTrue(browChips.any { it.contains("تینت") })

        val skinVisit = detail.visits.first { it.id == skincareVisitId }
        val skinChips = extractTechnicalChipsForVisit(skinVisit)
        assertTrue(skinChips.any { it.contains("دهیدراته") })
        assertTrue(skinChips.any { it.contains("هیالورونیک") })
        assertTrue(skinChips.any { it.contains("موعد ترمیم") })
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun phase2_removingSpecialty_changesCreationOptionsOnly_andPreservesHistoricalVisitsAndLedger() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val dao = InMemoryRozetDao()
            val repo = RozetRepository(dao)
            val store = InMemoryProfessionStore(
                initialCompleted = true,
                initialServices = listOf(ServiceCategory.NAIL, ServiceCategory.LASH)
            )
            val vm = RozetViewModel(
                realRepository = repo,
                professionStore = store,
                createIsolatedDemoDb = { error("Not needed in this test") }
            )

            val clientId = repo.addClient(
                fullName = "شقایق امینی",
                phone = "۰۹۱۳۶۶۶۷۷۸۸",
                preferredStyle = "ترمیم ناخن و اکستنشن مژه",
                nailShape = "بادامی",
                formulaNotes = "رابر بیس شیری",
                hairFormulaNotes = "",
                allergyNote = "",
                isVip = true
            )

            val nailVisitId = repo.recordVisitAndPayment(
                FreshVisitSubmission(
                    submissionKey = "keep-history-nail-1",
                    clientId = clientId,
                    appointmentId = null,
                    serviceCategory = ServiceCategory.NAIL,
                    serviceTitle = "ترمیم لمینت",
                    nailShape = "بادامی",
                    nailBaseMaterial = "رابر بیس شیری",
                    totalPrice = 650_000L,
                    paidToday = 650_000L,
                    paymentMethod = PaymentMethod.CARD_POS
                )
            )

            val lashVisitId = repo.recordVisitAndPayment(
                FreshVisitSubmission(
                    submissionKey = "keep-history-lash-1",
                    clientId = clientId,
                    appointmentId = null,
                    serviceCategory = ServiceCategory.LASH,
                    serviceTitle = "اکستنشن والیوم",
                    lashEyeMap = "عروسکی (۹-۱۱-۱۳-۱۲-۹)",
                    lashStyleTechnique = "والیوم ۳D",
                    totalPrice = 850_000L,
                    paidToday = 850_000L,
                    paymentMethod = PaymentMethod.CARD_TRANSFER
                )
            )

            // Specialist removes NAIL from «خدمات من», keeping ONLY LASH
            vm.openMyServicesSheet()
            assertTrue(vm.isMyServicesSheetOpen.value)
            vm.saveSelectedServices(listOf(ServiceCategory.LASH), fromOnboarding = false)
            assertFalse(vm.isMyServicesSheetOpen.value)
            assertEquals(listOf(ServiceCategory.LASH), vm.enabledServices.value)

            // New creation workspace must now strictly default to LASH (never NAIL)
            vm.openFreshVisitWorkspace(clientId = clientId)
            val workspaceStage = vm.appStage.value as AppStage.FreshVisit
            assertEquals(ServiceCategory.LASH, workspaceStage.workspace.initialServiceCategory)

            // Historical NAIL visit + LASH visit + full financial ledger remain 100% preserved!
            val detail = repo.observeClientDetail(clientId).first()!!
            assertEquals(2, detail.visits.size)
            assertTrue(detail.visits.any { it.id == nailVisitId && it.nailBaseMaterial == "رابر بیس شیری" })
            assertTrue(detail.visits.any { it.id == lashVisitId && it.lashStyleTechnique == "والیوم ۳D" })
            assertEquals(1_500_000L, detail.totalSpent)
            assertEquals(0L, detail.unpaidBalance)
            advanceUntilIdle()
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun phase2_serviceCatalog_normalizesOrderAndSummarizesAllSpecialties() {
        val normalized = ServiceCatalog.normalizeEnabled(
            listOf(ServiceCategory.SKINCARE, "UNKNOWN_ID", ServiceCategory.LASH, ServiceCategory.LASH)
        )
        // Canonical catalog order: LASH comes before SKINCARE, duplicates & unknown IDs stripped
        assertEquals(listOf(ServiceCategory.LASH, ServiceCategory.SKINCARE), normalized)

        // Empty list normalizes cleanly to empty list (caller guards against saving empty)
        assertTrue(ServiceCatalog.normalizeEnabled(emptyList()).isEmpty())

        // Summary labels stay clean for 1, 2, and 4 services
        assertEquals("موژولی • مژه و اکستنشن", ServiceCatalog.headerSummary(listOf(ServiceCategory.LASH)))
        assertEquals(
            "موژولی • ناخن و مژه",
            ServiceCatalog.headerSummary(listOf(ServiceCategory.NAIL, ServiceCategory.LASH))
        )
        val manySummary = ServiceCatalog.headerSummary(
            listOf(ServiceCategory.NAIL, ServiceCategory.LASH, ServiceCategory.BROW, ServiceCategory.SKINCARE)
        )
        assertTrue(manySummary.contains("ناخن"))
        assertTrue(manySummary.contains("مژه"))

        // All 6 ServiceCategory labels resolve to distinct Persian labels
        val labels = ServiceCatalog.allServices.map { ServiceCategory.label(it.id) }.toSet()
        assertEquals(6, labels.size)
    }

    @Test
    fun phase3_privatePhotoParse_isPureZeroDiskIo_andHandlesAllFormats() {
        // Non-existent path still parses without hitting disk (UI-thread safe)
        val parsedAbsolute = PrivatePhotoStorage.parsePrivateFileOrNull("/data/user/0/com.example/files/visit_photos/test_1.jpg")
        assertNotNull(parsedAbsolute)
        assertEquals("/data/user/0/com.example/files/visit_photos/test_1.jpg", parsedAbsolute!!.path)

        val parsedFileUri = PrivatePhotoStorage.parsePrivateFileOrNull("file:///data/user/0/com.example/files/visit_photos/test_2.jpg")
        assertNotNull(parsedFileUri)
        assertEquals("/data/user/0/com.example/files/visit_photos/test_2.jpg", parsedFileUri!!.path)

        // Bundled drawables, blanks, and content URIs return null cleanly
        assertNull(PrivatePhotoStorage.parsePrivateFileOrNull(null))
        assertNull(PrivatePhotoStorage.parsePrivateFileOrNull("   "))
        assertNull(PrivatePhotoStorage.parsePrivateFileOrNull("drawable:work_pastel_french"))
        assertNull(PrivatePhotoStorage.parsePrivateFileOrNull("content://media/picker/0/photo/1"))

        // Persian number parser preserves exact values without allocating intermediate lists
        assertEquals(1_250_000L, PersianFormatters.parseTomanInput("۱,۲۵۰,۰۰۰ تومان"))
        assertEquals(480_000L, PersianFormatters.parseTomanInput("٤٨٠٬٠٠٠"))
        assertEquals(0L, PersianFormatters.parseTomanInput("   "))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun phase4_frameZeroProfileResolution_andBidirectionalReturnStateIntegrity() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                val dao = InMemoryRozetDao()
                val repo = RozetRepository(dao, computationDispatcher = dispatcher)
                repo.seedDemoDataIfEmpty()
                val vm = RozetViewModel(
                    realRepository = repo,
                    createIsolatedDemoDb = { error("Not needed in this test") }
                )

                // Keep StateFlows warm exactly as the running Compose UI does
                val collectorJobs = listOf(
                    backgroundScope.launch { vm.allClients.collect {} },
                    backgroundScope.launch { vm.allVisits.collect {} },
                    backgroundScope.launch { vm.allAppointments.collect {} },
                    backgroundScope.launch { vm.paymentsWithClients.collect {} }
                )
                advanceUntilIdle()

                val targetClient = vm.allClients.value.first()
                val targetVisit = vm.allVisits.value.first { it.clientId == targetClient.id }

                // 1. Open ClientProfile from an appointment card -> Frame-0 synchronous resolution works immediately
                vm.openClientProfile(clientId = targetClient.id, sourceCardKey = "appt_42")
                val immediateDetail = vm.resolveClientDetailImmediate(targetClient.id)
                assertNotNull(immediateDetail)
                assertEquals(targetClient.id, immediateDetail!!.client.id)
                assertEquals(
                    AppStage.ClientProfile(clientId = targetClient.id, sourceCardKey = "appt_42"),
                    vm.appStage.value
                )

                // 2. Rapid duplicate tap on same client must NOT overwrite the originating sourceCardKey
                vm.openClientProfile(clientId = targetClient.id, sourceCardKey = "client_override_ignored")
                assertEquals(
                    "appt_42",
                    (vm.appStage.value as AppStage.ClientProfile).sourceCardKey
                )

                // 3. Open FreshVisit from a history card -> rapid double-tap must NOT overwrite workspace
                val refKey = "history_${targetVisit.id}"
                vm.openFreshVisitWorkspace(
                    clientId = targetClient.id,
                    serviceCategory = targetVisit.serviceCategory,
                    startedFromPriorSession = true,
                    sharedReferenceKey = refKey,
                    referenceVisitId = targetVisit.id
                )
                val firstWorkspaceStage = vm.appStage.value as AppStage.FreshVisit
                assertEquals(refKey, firstWorkspaceStage.workspace.sharedReferenceKey)
                assertEquals("appt_42", firstWorkspaceStage.returnCardKey)

                vm.openFreshVisitWorkspace(
                    clientId = targetClient.id,
                    serviceCategory = targetVisit.serviceCategory,
                    startedFromPriorSession = false,
                    sharedReferenceKey = "duplicate_ignored"
                )
                assertEquals(firstWorkspaceStage, vm.appStage.value)

                // 4. Back from FreshVisit returns to ClientProfile with original sourceCardKey intact (idempotent)
                vm.closeFreshVisitWorkspace()
                assertEquals(
                    AppStage.ClientProfile(clientId = targetClient.id, sourceCardKey = "appt_42"),
                    vm.appStage.value
                )
                // Calling closeFreshVisitWorkspace again while already on ClientProfile is a safe no-op
                vm.closeFreshVisitWorkspace()
                assertEquals(
                    AppStage.ClientProfile(clientId = targetClient.id, sourceCardKey = "appt_42"),
                    vm.appStage.value
                )

                // 5. Back from ClientProfile returns to MainTabs (idempotent on rapid double-back)
                vm.navigateBackFromProfile()
                assertEquals(AppStage.MainTabs, vm.appStage.value)
                vm.navigateBackFromProfile()
                assertEquals(AppStage.MainTabs, vm.appStage.value)

                // 6. Direct walk-in FreshVisit from MainTabs returns cleanly to MainTabs on back
                vm.openFreshVisitWorkspace(clientId = null)
                assertTrue(vm.appStage.value is AppStage.FreshVisit)
                vm.closeFreshVisitWorkspace()
                assertEquals(AppStage.MainTabs, vm.appStage.value)

                // 7. MainTabs back hierarchy: closes quick menu first -> returns to TODAY -> then yields to system
                vm.selectTab(StudioTab.CLIENTS)
                vm.toggleQuickMenu()
                assertTrue(vm.isQuickMenuOpen.value)
                assertTrue(vm.handleMainTabsBack())
                assertFalse(vm.isQuickMenuOpen.value)
                assertEquals(StudioTab.CLIENTS, vm.selectedTab.value)

                assertTrue(vm.handleMainTabsBack())
                assertEquals(StudioTab.TODAY, vm.selectedTab.value)

                assertFalse(vm.handleMainTabsBack())

                collectorJobs.forEach { it.cancel() }
                advanceUntilIdle()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun phase5_themes_haveHighContrast_andPersistAcrossRestarts() {
        fun contrastRatio(a: Color, b: Color): Float {
            val l1 = maxOf(a.luminance(), b.luminance())
            val l2 = minOf(a.luminance(), b.luminance())
            return (l1 + 0.05f) / (l2 + 0.05f)
        }

        // All 4 salon themes have distinct IDs, distinct Persian titles, 4 swatches, and strong WCAG contrast
        val presets = MojoliThemePreset.entries
        assertEquals(4, presets.size)
        assertEquals(4, presets.map { it.id }.toSet().size)
        assertEquals(4, presets.map { it.persianTitle }.toSet().size)

        presets.forEach { preset ->
            val p = preset.palette
            assertEquals(4, p.swatches.size)
            assertEquals(preset, MojoliThemePreset.fromId(preset.id))
            // Body ink on porcelain background & white card must exceed 10:1
            assertTrue(
                "Ink contrast too low on ${preset.id}",
                contrastRatio(p.ink, p.background) >= 10f
            )
            // White label on primary CTA must meet WCAG AA (>= 4.5:1)
            assertTrue(
                "Primary CTA contrast too low on ${preset.id}",
                contrastRatio(Color.White, p.primary) >= 4.5f
            )
            // Container text on container surface must exceed 6:1
            assertTrue(
                "Primary container contrast too low on ${preset.id}",
                contrastRatio(p.onPrimaryContainer, p.primaryContainer) >= 6f
            )
            // Muted text on card must exceed 4.5:1 for daily readability
            assertTrue(
                "Muted text contrast too low on ${preset.id}",
                contrastRatio(p.mutedText, p.card) >= 4.5f
            )
        }

        // Unknown / null IDs fall back safely to ROSE_CREAM
        assertEquals(MojoliThemePreset.ROSE_CREAM, MojoliThemePreset.fromId(null))
        assertEquals(MojoliThemePreset.ROSE_CREAM, MojoliThemePreset.fromId("unknown_theme"))

        // Theme selection persists in ProfessionStore and survives ViewModel recreation
        val dao = InMemoryRozetDao()
        val repo = RozetRepository(dao)
        val store = InMemoryProfessionStore(
            initialCompleted = true,
            initialServices = listOf(ServiceCategory.NAIL, ServiceCategory.LASH)
        )
        val vm1 = RozetViewModel(
            realRepository = repo,
            professionStore = store,
            createIsolatedDemoDb = { error("Not needed") }
        )
        assertEquals(MojoliThemePreset.ROSE_CREAM, vm1.selectedTheme.value)
        vm1.openThemeSheet()
        assertTrue(vm1.isThemeSheetOpen.value)

        vm1.selectTheme(MojoliThemePreset.PEACH_CORAL)
        assertEquals(MojoliThemePreset.PEACH_CORAL, vm1.selectedTheme.value)
        assertEquals(MojoliThemePreset.PEACH_CORAL.id, store.loadConfig().selectedThemeId)
        vm1.dismissThemeSheet()
        assertFalse(vm1.isThemeSheetOpen.value)

        // Simulate app restart with the same store -> restores PEACH_CORAL immediately
        val vm2 = RozetViewModel(
            realRepository = repo,
            professionStore = store,
            createIsolatedDemoDb = { error("Not needed") }
        )
        assertEquals(MojoliThemePreset.PEACH_CORAL, vm2.selectedTheme.value)
        assertEquals(listOf(ServiceCategory.NAIL, ServiceCategory.LASH), vm2.enabledServices.value)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun disabledServiceAppointment_opensOriginalServiceAndId_appliesDepositOnce_andLeavesSameDayEnabledAppointmentUntouched() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                val dao = InMemoryRozetDao()
                val repo = RozetRepository(dao, computationDispatcher = dispatcher)
                val store = InMemoryProfessionStore(
                    initialCompleted = true,
                    initialServices = listOf(ServiceCategory.NAIL, ServiceCategory.LASH)
                )
                val vm = RozetViewModel(
                    realRepository = repo,
                    professionStore = store,
                    createIsolatedDemoDb = { error("Not needed in this test") }
                )

                val collectorJobs = listOf(
                    backgroundScope.launch { vm.allClients.collect {} },
                    backgroundScope.launch { vm.allAppointments.collect {} },
                    backgroundScope.launch { vm.allVisits.collect {} },
                    backgroundScope.launch { vm.paymentsWithClients.collect {} }
                )
                advanceUntilIdle()

                val todayKey = PersianFormatters.todayDateKey()
                val todayJalali = PersianFormatters.jalaliDateWithYear(0)
                val twoDaysAgoKey = PersianFormatters.offsetDateKey(-2)
                val twoDaysAgoJalali = PersianFormatters.jalaliDateWithYear(-2)

                val clientId = repo.addClient(
                    fullName = "مهتا رضایی",
                    phone = "۰۹۱۲۱۱۱۹۹۸۸",
                    preferredStyle = "لمینت طبیعی و اکستنشن اسپایکی",
                    nailShape = "بادامی",
                    formulaNotes = "رابر بیس شیری",
                    hairFormulaNotes = "",
                    allergyNote = "",
                    isVip = true
                )

                // 1. Book a NAIL appointment for today with 200,000 deposit (received 2 days ago)
                val nailApptId = repo.addAppointment(
                    clientId = clientId,
                    dateKey = todayKey,
                    jalaliDateLabel = todayJalali,
                    timeSlot = "11:00",
                    serviceCategory = ServiceCategory.NAIL,
                    serviceTitle = "ترمیم لمینت ناخن",
                    estimatedPrice = 700_000L,
                    depositAmount = 200_000L,
                    depositMethod = PaymentMethod.CARD_TRANSFER,
                    note = "بیعانه ناخن",
                    depositReceivedDateKey = twoDaysAgoKey,
                    depositReceivedJalaliLabel = twoDaysAgoJalali
                )

                // 2. Book a LASH appointment for the SAME client on the SAME day with 150,000 deposit (received today)
                val lashApptId = repo.addAppointment(
                    clientId = clientId,
                    dateKey = todayKey,
                    jalaliDateLabel = todayJalali,
                    timeSlot = "15:00",
                    serviceCategory = ServiceCategory.LASH,
                    serviceTitle = "اکستنشن اسپایکی",
                    estimatedPrice = 900_000L,
                    depositAmount = 150_000L,
                    depositMethod = PaymentMethod.CARD_POS,
                    note = "بیعانه مژه",
                    depositReceivedDateKey = todayKey,
                    depositReceivedJalaliLabel = todayJalali
                )
                advanceUntilIdle()

                val nailApptBefore = dao.getAppointmentById(nailApptId)!!
                val lashApptBefore = dao.getAppointmentById(lashApptId)!!

                // Today's revenue before visit completion = 150,000 (LASH deposit received today)
                val todayRevenueBefore = repo.paymentsWithClients.first()
                    .filter { it.payment.dateKey == todayKey }
                    .sumOf { it.payment.amount }
                assertEquals(150_000L, todayRevenueBefore)

                // ClientDetail reports BOTH active appointments for today cleanly
                val detailBefore = repo.observeClientDetail(clientId).first()!!
                assertEquals(
                    listOf(nailApptId, lashApptId),
                    detailBefore.activeAppointmentsForToday(todayKey).map { it.id }
                )

                // 3. Disable NAIL in «خدمات من», keeping ONLY LASH active
                vm.saveSelectedServices(listOf(ServiceCategory.LASH), fromOnboarding = false)
                assertEquals(listOf(ServiceCategory.LASH), vm.enabledServices.value)

                // 4. Open the existing NAIL appointment from Today -> MUST stay bound to NAIL & nailApptId!
                vm.openFreshVisitWorkspace(
                    clientId = clientId,
                    linkedAppointment = nailApptBefore,
                    serviceCategory = nailApptBefore.serviceCategory
                )
                val nailStage = vm.appStage.value as AppStage.FreshVisit
                assertEquals(ServiceCategory.NAIL, nailStage.workspace.initialServiceCategory)
                assertEquals(nailApptId, nailStage.workspace.linkedAppointment?.id)

                // UI resolution helpers must also strictly preserve NAIL & nailApptId (never fall back to LASH!)
                assertEquals(
                    ServiceCategory.NAIL,
                    resolveInitialServiceCategory(nailStage.workspace, vm.enabledServices.value)
                )
                val resolvedAppt = resolveActiveAppointmentForFreshVisit(
                    linkedAppointment = nailStage.workspace.linkedAppointment,
                    allAppointments = listOf(nailApptBefore, lashApptBefore),
                    selectedClientId = clientId,
                    serviceCategory = ServiceCategory.NAIL,
                    todayKey = todayKey
                )
                assertEquals(nailApptId, resolvedAppt?.id)

                // 5. Submit the NAIL visit: total 700,000, deposit 200,000 applied once, paidToday 500,000
                vm.submitFreshVisit(
                    FreshVisitSubmission(
                        submissionKey = nailStage.workspace.submissionKey,
                        clientId = clientId,
                        appointmentId = nailApptId,
                        serviceCategory = ServiceCategory.NAIL,
                        serviceTitle = "ترمیم لمینت ناخن",
                        nailShape = "بادامی",
                        nailBaseMaterial = "رابر بیس شیری",
                        totalPrice = 700_000L,
                        paidToday = 500_000L,
                        paymentMethod = PaymentMethod.CARD_POS
                    )
                )
                advanceUntilIdle()

                // Verify NAIL visit & deposit applied strictly ONCE
                val detailAfter = repo.observeClientDetail(clientId).first()!!
                assertEquals(1, detailAfter.visits.size)
                val nailVisit = detailAfter.visits.first()
                assertEquals(ServiceCategory.NAIL, nailVisit.serviceCategory)
                assertEquals(nailApptId, nailVisit.appointmentId)
                assertEquals(200_000L, nailVisit.depositApplied)
                assertEquals(700_000L, nailVisit.paidAmount)
                assertEquals(PaymentStatus.PAID, nailVisit.paymentStatus)

                // Verify strictly nailAppt is completed while same-day lashAppt is 100% untouched
                val nailApptAfter = dao.getAppointmentById(nailApptId)!!
                assertEquals(AppointmentStatus.COMPLETED, nailApptAfter.status)
                assertEquals(nailVisit.id, nailApptAfter.linkedVisitId)
                assertEquals(nailVisit.id, nailApptAfter.depositAppliedVisitId)

                val lashApptAfter = dao.getAppointmentById(lashApptId)!!
                assertEquals(AppointmentStatus.SCHEDULED, lashApptAfter.status)
                assertNull(lashApptAfter.linkedVisitId)
                assertNull(lashApptAfter.depositAppliedVisitId)
                assertEquals(150_000L, lashApptAfter.depositAmount)

                // Pending deposits now contains strictly lashAppt, NOT nailAppt
                val pendingDepositApptIds = repo.pendingDeposits.first().map { it.appointment.id }
                assertEquals(listOf(lashApptId), pendingDepositApptIds)
                assertEquals(
                    listOf(lashApptId),
                    detailAfter.activeAppointmentsForToday(todayKey).map { it.id }
                )

                // Today's cash revenue increased strictly by 500,000 (150k lash deposit + 500k nail balance = 650k)
                // and twoDaysAgoKey retains strictly the 200k nail deposit
                val paymentsAfter = repo.paymentsWithClients.first()
                assertEquals(
                    todayRevenueBefore + 500_000L,
                    paymentsAfter.filter { it.payment.dateKey == todayKey }.sumOf { it.payment.amount }
                )
                assertEquals(
                    200_000L,
                    paymentsAfter.filter { it.payment.dateKey == twoDaysAgoKey }.sumOf { it.payment.amount }
                )

                // Re-submitting against nailApptId even with a new submissionKey must NEVER double-count
                val retryVisitId = repo.recordVisitAndPayment(
                    FreshVisitSubmission(
                        submissionKey = "disabled-nail-retry-different-key",
                        clientId = clientId,
                        appointmentId = nailApptId,
                        serviceCategory = ServiceCategory.NAIL,
                        serviceTitle = "ترمیم لمینت ناخن",
                        totalPrice = 700_000L,
                        paidToday = 500_000L,
                        paymentMethod = PaymentMethod.CARD_POS
                    )
                )
                assertEquals(nailVisit.id, retryVisitId)
                assertEquals(1, repo.allVisits.first().size)

                // 6. Opening a NEW / unlinked walk-in Fresh Visit form STILL hides disabled NAIL and clamps to LASH
                vm.openFreshVisitWorkspace(
                    clientId = clientId,
                    linkedAppointment = null,
                    serviceCategory = ServiceCategory.NAIL
                )
                val walkInStage = vm.appStage.value as AppStage.FreshVisit
                assertEquals(ServiceCategory.LASH, walkInStage.workspace.initialServiceCategory)
                assertNull(walkInStage.workspace.linkedAppointment)
                assertEquals(
                    ServiceCategory.LASH,
                    resolveInitialServiceCategory(walkInStage.workspace, vm.enabledServices.value)
                )
                val walkInMatchedAppt = resolveActiveAppointmentForFreshVisit(
                    linkedAppointment = null,
                    allAppointments = listOf(nailApptAfter, lashApptAfter),
                    selectedClientId = clientId,
                    serviceCategory = ServiceCategory.LASH,
                    todayKey = todayKey
                )
                assertEquals(lashApptId, walkInMatchedAppt?.id)

                collectorJobs.forEach { it.cancel() }
                advanceUntilIdle()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun salonReadiness_rescheduleAndCancelDeposit_conflictDetection_and_strictValidation() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val dao = InMemoryRozetDao()
            val repo = RozetRepository(dao)
            val store = InMemoryProfessionStore(
                initialCompleted = true,
                initialServices = listOf(ServiceCategory.NAIL, ServiceCategory.LASH)
            )
            val vm = RozetViewModel(
                realRepository = repo,
                professionStore = store,
                createIsolatedDemoDb = { error("Not needed in this test") }
            )

            // 1. Strict amount & time validation + Jalali offset roundtrip
            assertEquals(1_250_000L, PersianFormatters.parseStrictTomanOrNull("۱,۲۵۰,۰۰۰"))
            assertEquals(0L, PersianFormatters.parseStrictTomanOrNull(""))
            assertNull(PersianFormatters.parseStrictTomanOrNull("12abc"))
            assertNull(PersianFormatters.parseStrictTomanOrNull("-50000"))
            assertNull(PersianFormatters.parseStrictTomanOrNull("99999999999999"))

            assertEquals("16:15", PersianFormatters.normalizeTimeSlotOrNull("۱۶:۱۵"))
            assertEquals("09:05", PersianFormatters.normalizeTimeSlotOrNull("9:5"))
            assertNull(PersianFormatters.normalizeTimeSlotOrNull("25:00"))
            assertNull(PersianFormatters.normalizeTimeSlotOrNull("۱۴:۶۰"))

            val nextWeekParts = PersianFormatters.jalaliPartsForOffset(7)
            assertEquals(7, PersianFormatters.dayOffsetFromJalali(nextWeekParts.first, nextWeekParts.second, nextWeekParts.third))
            assertEquals(7, PersianFormatters.dayOffsetFromDateKey(PersianFormatters.offsetDateKey(7)))

            // 2. Book appointment for next week (+7) with deposit, reschedule in-place to +9
            val clientA = repo.addClient("سارا محمدی", "۰۹۱۲۱۱۱۱۱۱۱", "لمینت", "بادامی", "", "", "", false)
            val clientB = repo.addClient("مینا حسینی", "۰۹۱۲۲۲۲۲۲۲۲", "ژلیش", "بیضی", "", "", "", false)

            vm.openNewAppointmentSheet(clientA, initialDayOffset = 7)
            vm.saveAppointment(
                clientId = clientA,
                dayOffset = 7,
                timeSlot = "۱۶:۱۵",
                serviceCategory = ServiceCategory.NAIL,
                serviceTitle = "ترمیم لمینت",
                estimatedPrice = 700_000L,
                depositAmount = 200_000L,
                depositMethod = PaymentMethod.CARD_TRANSFER,
                note = "نوبت هفتهٔ بعد"
            )
            advanceUntilIdle()
            assertEquals(StudioSheet.None, vm.activeSheet.value)
            assertEquals(1, repo.allAppointments.first().size)
            assertEquals(1, repo.paymentsWithClients.first().size)
            val apptAId = repo.allAppointments.first().first().id
            assertEquals("16:15", repo.allAppointments.first().first().timeSlot)
            assertEquals(PersianFormatters.offsetDateKey(7), repo.allAppointments.first().first().dateKey)

            // Reschedule in-place to +9 at 18:45 -> MUST keep same ID and strictly 1 deposit payment
            vm.openManageAppointmentSheet(apptAId)
            vm.rescheduleAppointment(
                appointmentId = apptAId,
                newDayOffset = 9,
                newTimeSlot = "۱۸:۴۵",
                newNote = "جابه‌جا شده با هماهنگی مشتری"
            )
            advanceUntilIdle()
            assertEquals(StudioSheet.None, vm.activeSheet.value)
            assertEquals(1, repo.allAppointments.first().size)
            assertEquals(1, repo.paymentsWithClients.first().size)
            val rescheduled = dao.getAppointmentById(apptAId)!!
            assertEquals(PersianFormatters.offsetDateKey(9), rescheduled.dateKey)
            assertEquals("18:45", rescheduled.timeSlot)
            assertEquals(200_000L, rescheduled.depositAmount)

            // 3. Conflict detection rejects overlapping time when allowTimeConflict = false, permits when true
            vm.openNewAppointmentSheet(clientB, initialDayOffset = 9)
            vm.saveAppointment(
                clientId = clientB,
                dayOffset = 9,
                timeSlot = "18:45",
                serviceCategory = ServiceCategory.LASH,
                serviceTitle = "اکستنشن اسپایکی",
                estimatedPrice = 850_000L,
                depositAmount = 250_000L,
                depositMethod = PaymentMethod.CARD_TRANSFER,
                note = "",
                allowTimeConflict = false
            )
            advanceUntilIdle()
            assertTrue(vm.activeSheet.value is StudioSheet.NewAppointment)
            assertEquals(1, repo.allAppointments.first().size) // Blocked!

            // Explicit confirmation allows booking
            vm.saveAppointment(
                clientId = clientB,
                dayOffset = 9,
                timeSlot = "18:45",
                serviceCategory = ServiceCategory.LASH,
                serviceTitle = "اکستنشن اسپایکی",
                estimatedPrice = 850_000L,
                depositAmount = 250_000L,
                depositMethod = PaymentMethod.CARD_TRANSFER,
                note = "",
                allowTimeConflict = true
            )
            advanceUntilIdle()
            assertEquals(StudioSheet.None, vm.activeSheet.value)
            assertEquals(2, repo.allAppointments.first().size)
            val apptBId = repo.allAppointments.first().first { it.clientId == clientB }.id

            // 4. Canceling deposit-bearing appointment preserves original deposit payment & surfaces transparently
            val totalBeforeCancel = repo.paymentsWithClients.first().sumOf { it.payment.amount }
            assertEquals(450_000L, totalBeforeCancel)
            vm.openManageAppointmentSheet(apptBId)
            vm.cancelAppointment(apptBId)
            advanceUntilIdle()

            assertEquals(StudioSheet.None, vm.activeSheet.value)
            assertEquals(AppointmentStatus.CANCELED, dao.getAppointmentById(apptBId)!!.status)
            // Deposit payment MUST remain intact in ledger (never silently deleted or refunded)
            assertEquals(450_000L, repo.paymentsWithClients.first().sumOf { it.payment.amount })
            assertEquals(2, repo.paymentsWithClients.first().size)
            // Removed from open pendingDeposits, surfaced in canceledDeposits
            assertTrue(repo.pendingDeposits.first().none { it.appointment.id == apptBId })
            assertTrue(repo.canceledDeposits.first().any { it.appointment.id == apptBId && it.appointment.depositAmount == 250_000L })
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun salonReadiness_multiAppointmentDisambiguation_and_clientSwitchDraftGuard() {
        val todayKey = PersianFormatters.todayDateKey()
        val appt1 = AppointmentEntity(
            id = 10L,
            clientId = 1L,
            dateKey = todayKey,
            jalaliDateLabel = "امروز",
            timeSlot = "10:00",
            serviceCategory = ServiceCategory.NAIL,
            serviceTitle = "ترمیم لمینت",
            estimatedPrice = 600_000L,
            depositAmount = 100_000L,
            status = AppointmentStatus.SCHEDULED
        )
        val appt2 = appt1.copy(id = 11L, timeSlot = "17:00", depositAmount = 200_000L)
        val all = listOf(appt1, appt2)

        assertEquals(2, findOpenAppointmentsForFreshVisit(all, 1L, ServiceCategory.NAIL, todayKey).size)
        // With 2 open same-service appointments today, resolver MUST NOT guess either one
        assertNull(
            resolveActiveAppointmentForFreshVisit(
                linkedAppointment = null,
                allAppointments = all,
                selectedClientId = 1L,
                serviceCategory = ServiceCategory.NAIL,
                todayKey = todayKey
            )
        )
        // Explicit user selection binds strictly the chosen appointment
        assertEquals(
            11L,
            resolveActiveAppointmentForFreshVisit(
                linkedAppointment = null,
                allAppointments = all,
                selectedClientId = 1L,
                serviceCategory = ServiceCategory.NAIL,
                todayKey = todayKey,
                explicitSelectedAppointmentId = 11L
            )?.id
        )
        // Explicit walk-in keeps appointment unbound
        assertNull(
            resolveActiveAppointmentForFreshVisit(
                linkedAppointment = null,
                allAppointments = all,
                selectedClientId = 1L,
                serviceCategory = ServiceCategory.NAIL,
                todayKey = todayKey,
                explicitWalkIn = true
            )
        )

        // Client-switch draft guard accurately detects dirty vs pristine form state
        assertFalse(
            hasFreshVisitDraft(
                privatePhotoPath = null,
                generalNote = "",
                totalPriceInput = "",
                paidTodayInput = "",
                paymentNote = "",
                carriedKeys = emptySet(),
                nailShape = "",
                nailBaseMaterial = "",
                nailDesignCode = "",
                hairColorFormula = "",
                hairOxidantRatio = "",
                hairProcessingMinutes = "",
                hairCareNote = "",
                lashEyeMap = "",
                lashStyleTechnique = "",
                lashCurlThickness = "",
                lashAdhesiveNote = "",
                specialtyPrimarySpec = "",
                specialtySecondarySpec = "",
                specialtyCareNote = "",
                nextRefillJalaliLabel = "",
                serviceTitle = ServiceCatalog.defaultTitleFor(ServiceCategory.NAIL),
                serviceCategory = ServiceCategory.NAIL
            )
        )
        assertTrue(
            hasFreshVisitDraft(
                privatePhotoPath = "/files/private_visit_photos/p1.jpg",
                generalNote = "",
                totalPriceInput = "",
                paidTodayInput = "",
                paymentNote = "",
                carriedKeys = emptySet(),
                nailShape = "",
                nailBaseMaterial = "",
                nailDesignCode = "",
                hairColorFormula = "",
                hairOxidantRatio = "",
                hairProcessingMinutes = "",
                hairCareNote = "",
                lashEyeMap = "",
                lashStyleTechnique = "",
                lashCurlThickness = "",
                lashAdhesiveNote = "",
                specialtyPrimarySpec = "",
                specialtySecondarySpec = "",
                specialtyCareNote = "",
                nextRefillJalaliLabel = "",
                serviceTitle = ServiceCatalog.defaultTitleFor(ServiceCategory.NAIL),
                serviceCategory = ServiceCategory.NAIL
            )
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun jalaliCalendar_monthSwitch_bookedAndEmptyDays_bookFromSelectedDay_and_midnightPinning() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        val originalClock = PersianFormatters.clockNowMillisProvider
        try {
            runTest(dispatcher) {
            // Freeze clock at 2026-12-13 23:55 local time (1405/09/22)
            val beforeMidnightCal = java.util.Calendar.getInstance().apply {
                set(2026, java.util.Calendar.DECEMBER, 13, 23, 55, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            var fakeNowMillis = beforeMidnightCal.timeInMillis
            PersianFormatters.clockNowMillisProvider = { fakeNowMillis }

            val dao = InMemoryRozetDao()
            val repo = RozetRepository(dao, computationDispatcher = dispatcher)
            val vm = RozetViewModel(
                realRepository = repo,
                createIsolatedDemoDb = { error("Not used") },
                professionStore = InMemoryProfessionStore(initialCompleted = true)
            )
            val collectorJob = launch { vm.selectedDayAppointments.collect {} }

            val clientId = repo.addClient("سارا رضایی", "۰۹۱۲۳۴۵۶۷۸۹", "لمینت", "بادامی", "", "", "", false)
            val todayKey = "2026-12-13"
            assertEquals(todayKey, vm.todayDateKey.value)
            assertEquals(todayKey, vm.selectedDateKey.value)

            // Seed one appointment today and one appointment in the NEXT Jalali month (Dey 1405 -> 1405/10/15)
            val nextMonthBusyKey = PersianFormatters.dateKeyFromJalali(1405, 10, 15)
            val nextMonthEmptyKey = PersianFormatters.dateKeyFromJalali(1405, 10, 18)

            repo.addAppointment(
                clientId = clientId,
                dateKey = todayKey,
                jalaliDateLabel = PersianFormatters.jalaliDateWithYearForDateKey(todayKey),
                timeSlot = "11:00",
                serviceCategory = ServiceCategory.NAIL,
                serviceTitle = "ترمیم امروز",
                estimatedPrice = 600_000L,
                depositAmount = 0L,
                depositMethod = PaymentMethod.CARD_TRANSFER,
                note = ""
            )
            repo.addAppointment(
                clientId = clientId,
                dateKey = nextMonthBusyKey,
                jalaliDateLabel = PersianFormatters.jalaliDateWithYearForDateKey(nextMonthBusyKey),
                timeSlot = "15:30",
                serviceCategory = ServiceCategory.NAIL,
                serviceTitle = "ترمیم ماه بعد",
                estimatedPrice = 750_000L,
                depositAmount = 150_000L,
                depositMethod = PaymentMethod.CARD_TRANSFER,
                note = ""
            )
            advanceUntilIdle()
            assertEquals(1, vm.selectedDayAppointments.value.size)
            assertEquals("ترمیم امروز", vm.selectedDayAppointments.value.first().appointment.serviceTitle)

            // 1. Pick booked day in next Jalali month -> list & label match that exact date
            vm.openCalendarSheet()
            assertTrue(vm.isCalendarSheetOpen.value)
            vm.selectDateKey(nextMonthBusyKey)
            advanceUntilIdle()
            assertFalse(vm.isCalendarSheetOpen.value)
            assertEquals(nextMonthBusyKey, vm.selectedDateKey.value)
            assertEquals(1, vm.selectedDayAppointments.value.size)
            assertEquals("ترمیم ماه بعد", vm.selectedDayAppointments.value.first().appointment.serviceTitle)
            assertEquals(
                "۱۵ دی",
                PersianFormatters.relativeDayTitleForDateKey(nextMonthBusyKey, todayKey)
            )

            // 2. Pick empty day in that same next month -> empty list, then book directly from that selected day
            vm.selectDateKey(nextMonthEmptyKey)
            advanceUntilIdle()
            assertTrue(vm.selectedDayAppointments.value.isEmpty())

            vm.openNewAppointmentSheet(clientId = clientId)
            val sheet = vm.activeSheet.value as StudioSheet.NewAppointment
            assertEquals(nextMonthEmptyKey, sheet.initialDateKey)

            vm.saveAppointmentForDateKey(
                clientId = clientId,
                dateKey = sheet.initialDateKey,
                timeSlot = "14:15",
                serviceCategory = ServiceCategory.NAIL,
                serviceTitle = "نوبت ثبت‌شده از روز خالی",
                estimatedPrice = 650_000L,
                depositAmount = 0L,
                depositMethod = PaymentMethod.CARD_TRANSFER,
                note = ""
            )
            advanceUntilIdle()
            assertEquals(StudioSheet.None, vm.activeSheet.value)
            assertEquals(nextMonthEmptyKey, vm.selectedDateKey.value)
            assertEquals(1, vm.selectedDayAppointments.value.size)
            assertEquals("نوبت ثبت‌شده از روز خالی", vm.selectedDayAppointments.value.first().appointment.serviceTitle)

            // 3. Midnight rollover test: clock advances 10 minutes from 23:55 Dec 13 -> 00:05 Dec 14
            val afterMidnightCal = java.util.Calendar.getInstance().apply {
                set(2026, java.util.Calendar.DECEMBER, 14, 0, 5, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            fakeNowMillis = afterMidnightCal.timeInMillis
            vm.refreshTodayIfNeeded()
            advanceUntilIdle()

            // Today advances to 2026-12-14, while user's pinned date (1405/10/18) MUST NOT SHIFT!
            assertEquals("2026-12-14", vm.todayDateKey.value)
            assertEquals(nextMonthEmptyKey, vm.selectedDateKey.value)
            assertEquals(1, vm.selectedDayAppointments.value.size)
            assertEquals("نوبت ثبت‌شده از روز خالی", vm.selectedDayAppointments.value.first().appointment.serviceTitle)

            // 4. Quick return to Today now lands cleanly on the NEW today (2026-12-14)
            vm.selectToday()
            advanceUntilIdle()
            assertEquals("2026-12-14", vm.selectedDateKey.value)
            assertEquals(0, vm.selectedDayOffset.value)
            assertEquals("امروز", PersianFormatters.relativeDayTitleForDateKey(vm.selectedDateKey.value, vm.todayDateKey.value))

            collectorJob.cancel()
            }
        } finally {
            PersianFormatters.clockNowMillisProvider = originalClock
            Dispatchers.resetMain()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun mainTabsSwipe_overlayLocks_and_statePreservationAcrossTabSwitches() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
        val dao = InMemoryRozetDao()
        val repo = RozetRepository(dao, computationDispatcher = dispatcher)
        val vm = RozetViewModel(
            realRepository = repo,
            createIsolatedDemoDb = { error("Not used") },
            professionStore = InMemoryProfessionStore(initialCompleted = true)
        )
        val clientId = repo.addClient("نگین مرادی", "۰۹۱۲۹۹۹۸۸۷۷", "ژلیش", "بیضی", "", "", "", true)
        val sampleVisit = VisitEntity(
            id = 99L,
            clientId = clientId,
            visitDateTimestamp = System.currentTimeMillis(),
            jalaliDateLabel = "۲۲ آذر ۱۴۰۵",
            serviceCategory = ServiceCategory.NAIL,
            serviceTitle = "ژلیش",
            nailFormulaNote = "",
            totalPrice = 400_000L,
            paidAmount = 400_000L,
            paymentMethod = PaymentMethod.CARD_POS,
            paymentStatus = PaymentStatus.PAID
        )

        // Initially on MainTabs with no overlay -> swipe enabled
        advanceUntilIdle()
        assertTrue(vm.isMainTabSwipeEnabled.value)

        // Quick menu blocks swipe
        vm.toggleQuickMenu()
        advanceUntilIdle()
        assertFalse(vm.isMainTabSwipeEnabled.value)
        vm.dismissQuickMenu()
        advanceUntilIdle()
        assertTrue(vm.isMainTabSwipeEnabled.value)

        // Calendar sheet blocks swipe
        vm.openCalendarSheet()
        advanceUntilIdle()
        assertFalse(vm.isMainTabSwipeEnabled.value)
        vm.dismissCalendarSheet()
        advanceUntilIdle()
        assertTrue(vm.isMainTabSwipeEnabled.value)

        // Appointment sheet blocks swipe
        vm.openNewAppointmentSheet()
        advanceUntilIdle()
        assertFalse(vm.isMainTabSwipeEnabled.value)
        vm.dismissSheet()
        advanceUntilIdle()
        assertTrue(vm.isMainTabSwipeEnabled.value)

        // Settings / Services / Theme sheets block swipe
        vm.openSettingsSheet()
        advanceUntilIdle()
        assertFalse(vm.isMainTabSwipeEnabled.value)
        vm.dismissSettingsSheet()
        advanceUntilIdle()
        assertTrue(vm.isMainTabSwipeEnabled.value)

        vm.openMyServicesSheet()
        advanceUntilIdle()
        assertFalse(vm.isMainTabSwipeEnabled.value)
        vm.dismissMyServicesSheet()
        advanceUntilIdle()
        assertTrue(vm.isMainTabSwipeEnabled.value)

        vm.openThemeSheet()
        advanceUntilIdle()
        assertFalse(vm.isMainTabSwipeEnabled.value)
        vm.dismissThemeSheet()
        advanceUntilIdle()
        assertTrue(vm.isMainTabSwipeEnabled.value)

        // Photo lightbox blocks swipe
        vm.openPhotoLightbox(sampleVisit, "نگین مرادی")
        advanceUntilIdle()
        assertFalse(vm.isMainTabSwipeEnabled.value)
        vm.dismissPhotoLightbox()
        advanceUntilIdle()
        assertTrue(vm.isMainTabSwipeEnabled.value)

        // ClientProfile & FreshVisit sub-stages block swipe
        vm.openClientProfile(clientId, "client_$clientId")
        advanceUntilIdle()
        assertFalse(vm.isMainTabSwipeEnabled.value)
        vm.openFreshVisitWorkspace(clientId = clientId)
        advanceUntilIdle()
        assertFalse(vm.isMainTabSwipeEnabled.value)
        vm.closeFreshVisitWorkspace()
        advanceUntilIdle()
        assertFalse(vm.isMainTabSwipeEnabled.value)
        vm.navigateBackFromProfile()
        advanceUntilIdle()
        assertTrue(vm.isMainTabSwipeEnabled.value)

        // State preservation across round-trip tab switches (Today -> Clients -> Finance -> Today)
        val pinnedDate = PersianFormatters.dateKeyFromJalali(1405, 11, 5)
        vm.selectDateKey(pinnedDate)
        vm.selectScheduleFilter(ScheduleFilter.UPCOMING)

        vm.selectTab(StudioTab.CLIENTS)
        vm.updateClientSearch("نگین")
        vm.selectClientFilter(ClientFilter.VIP)

        vm.selectTab(StudioTab.FINANCE)
        vm.selectFinanceMethodFilter(PaymentMethod.CARD_TRANSFER)

        vm.selectTab(StudioTab.TODAY)
        assertEquals(pinnedDate, vm.selectedDateKey.value)
        assertEquals(ScheduleFilter.UPCOMING, vm.scheduleFilter.value)
        assertEquals("نگین", vm.clientSearchQuery.value)
        assertEquals(ClientFilter.VIP, vm.clientFilter.value)
        assertEquals(PaymentMethod.CARD_TRANSFER, vm.financeMethodFilter.value)
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    /**
     * Faithful in-memory Room DAO backing the real default transaction methods on RozetDao.
     */
    private class InMemoryRozetDao : RozetDao {
        var failNextInsertClient = false
        var failNextInsertAppointment = false
        var failNextInsertVisit = false

        private var nextClientId = 1L
        private var nextApptId = 1L
        private var nextVisitId = 1L
        private var nextPaymentId = 1L

        private val clientsFlow = MutableStateFlow<List<ClientEntity>>(emptyList())
        private val appointmentsFlow = MutableStateFlow<List<AppointmentEntity>>(emptyList())
        private val visitsFlow = MutableStateFlow<List<VisitEntity>>(emptyList())
        private val paymentsFlow = MutableStateFlow<List<PaymentEntity>>(emptyList())

        override fun observeClients(): Flow<List<ClientEntity>> = clientsFlow
        override suspend fun getClientCount(): Int = clientsFlow.value.size
        override suspend fun getClientByName(fullName: String): ClientEntity? =
            clientsFlow.value.firstOrNull { it.fullName == fullName }

        override fun observeClientById(clientId: Long): Flow<ClientEntity?> =
            clientsFlow.map { list -> list.firstOrNull { it.id == clientId } }

        override fun observeAllAppointments(): Flow<List<AppointmentEntity>> = appointmentsFlow
        override fun observeAppointmentsByDate(dateKey: String): Flow<List<AppointmentEntity>> =
            appointmentsFlow.map { list -> list.filter { it.dateKey == dateKey }.sortedBy { it.timeSlot } }

        override suspend fun getAppointmentById(appointmentId: Long): AppointmentEntity? =
            appointmentsFlow.value.firstOrNull { it.id == appointmentId }

        override fun observeAllVisits(): Flow<List<VisitEntity>> =
            visitsFlow.map { it.sortedWith(compareByDescending<VisitEntity> { v -> v.visitDateTimestamp }.thenByDescending { v -> v.id }) }

        override fun observeVisitsByClient(clientId: Long): Flow<List<VisitEntity>> =
            observeAllVisits().map { list -> list.filter { it.clientId == clientId } }

        override suspend fun getLatestCompletedVisitForService(clientId: Long, serviceCategory: String): VisitEntity? =
            observeVisitsByClient(clientId).first().firstOrNull { it.isCompleted && it.serviceCategory == serviceCategory }

        override fun observeLatestCompletedVisitForService(clientId: Long, serviceCategory: String): Flow<VisitEntity?> =
            observeVisitsByClient(clientId).map { list ->
                list.firstOrNull { it.isCompleted && it.serviceCategory == serviceCategory }
            }

        override suspend fun getVisitById(visitId: Long): VisitEntity? =
            visitsFlow.value.firstOrNull { it.id == visitId }

        override suspend fun getVisitBySubmissionKey(submissionKey: String): VisitEntity? =
            visitsFlow.value.firstOrNull { it.clientSubmissionKey == submissionKey }

        override suspend fun countVisitsByClientAndCategory(clientId: Long, serviceCategory: String): Int =
            visitsFlow.value.count { it.clientId == clientId && it.serviceCategory == serviceCategory }

        override fun observeAllPayments(): Flow<List<PaymentEntity>> =
            paymentsFlow.map { it.sortedWith(compareByDescending<PaymentEntity> { p -> p.paidAt }.thenByDescending { p -> p.id }) }

        override fun observePaymentsByClient(clientId: Long): Flow<List<PaymentEntity>> =
            observeAllPayments().map { list -> list.filter { it.clientId == clientId } }

        override suspend fun countDepositPaymentsForAppointment(appointmentId: Long): Int =
            paymentsFlow.value.count { it.appointmentId == appointmentId && it.isDeposit }

        override suspend fun linkDepositPaymentToVisit(appointmentId: Long, visitId: Long) {
            paymentsFlow.value = paymentsFlow.value.map { p ->
                if (p.appointmentId == appointmentId && p.isDeposit && p.visitId == null) {
                    p.copy(visitId = visitId)
                } else {
                    p
                }
            }
        }

        override suspend fun insertClient(client: ClientEntity): Long {
            if (failNextInsertClient) {
                failNextInsertClient = false
                throw IllegalStateException("Simulated DB write error on client")
            }
            val id = nextClientId++
            clientsFlow.value = clientsFlow.value + client.copy(id = id)
            return id
        }

        override suspend fun updateClientCoverPhoto(clientId: Long, photoRef: String) {
            clientsFlow.value = clientsFlow.value.map {
                if (it.id == clientId) it.copy(coverPhotoRef = photoRef) else it
            }
        }

        override suspend fun updateClientHairFormula(clientId: Long, hairFormulaNotes: String) {
            clientsFlow.value = clientsFlow.value.map {
                if (it.id == clientId) it.copy(hairFormulaNotes = hairFormulaNotes) else it
            }
        }

        override suspend fun insertAppointment(appointment: AppointmentEntity): Long {
            if (failNextInsertAppointment) {
                failNextInsertAppointment = false
                throw IllegalStateException("Simulated DB write error on appointment")
            }
            val id = nextApptId++
            appointmentsFlow.value = appointmentsFlow.value + appointment.copy(id = id)
            return id
        }

        override suspend fun updateAppointmentCompletionWithDeposit(
            appointmentId: Long,
            status: String,
            linkedVisitId: Long?,
            depositAppliedVisitId: Long?
        ) {
            appointmentsFlow.value = appointmentsFlow.value.map {
                if (it.id == appointmentId) {
                    it.copy(
                        status = status,
                        linkedVisitId = linkedVisitId,
                        depositAppliedVisitId = depositAppliedVisitId
                    )
                } else it
            }
        }

        override suspend fun updateAppointmentStatus(appointmentId: Long, status: String) {
            appointmentsFlow.value = appointmentsFlow.value.map {
                if (it.id == appointmentId) it.copy(status = status) else it
            }
        }

        override suspend fun rescheduleAppointment(
            appointmentId: Long,
            dateKey: String,
            jalaliDateLabel: String,
            timeSlot: String,
            note: String
        ) {
            appointmentsFlow.value = appointmentsFlow.value.map {
                if (it.id == appointmentId && it.linkedVisitId == null) {
                    it.copy(
                        dateKey = dateKey,
                        jalaliDateLabel = jalaliDateLabel,
                        timeSlot = timeSlot,
                        note = note
                    )
                } else it
            }
        }

        override suspend fun getActiveAppointmentsAtSlot(dateKey: String, timeSlot: String): List<AppointmentEntity> =
            appointmentsFlow.value.filter {
                it.dateKey == dateKey &&
                    it.timeSlot == timeSlot &&
                    it.status != AppointmentStatus.CANCELED &&
                    it.status != AppointmentStatus.COMPLETED
            }

        override suspend fun insertVisit(visit: VisitEntity): Long {
            if (failNextInsertVisit) {
                failNextInsertVisit = false
                throw IllegalStateException("Simulated DB write error on visit")
            }
            require(visitsFlow.value.none { it.clientSubmissionKey == visit.clientSubmissionKey }) {
                "UNIQUE constraint failed: visits.clientSubmissionKey"
            }
            val id = nextVisitId++
            visitsFlow.value = visitsFlow.value + visit.copy(id = id)
            return id
        }

        override suspend fun insertPayment(payment: PaymentEntity): Long {
            val id = nextPaymentId++
            paymentsFlow.value = paymentsFlow.value + payment.copy(id = id)
            return id
        }

        override suspend fun updateVisitPaidAmount(visitId: Long, newPaidAmount: Long, newStatus: String) {
            visitsFlow.value = visitsFlow.value.map {
                if (it.id == visitId) it.copy(paidAmount = newPaidAmount, paymentStatus = newStatus) else it
            }
        }
    }
}
