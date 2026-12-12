package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppointmentStatus
import com.example.data.local.PaymentMethod
import com.example.data.local.RozetDatabase
import com.example.data.local.ServiceCategory
import com.example.data.repository.FreshVisitSubmission
import com.example.data.repository.RozetRepository
import com.example.util.PersianFormatters
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read persian app name from resources`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("رُزِت", appName)
    }

    @Test
    fun `recording new visit appends without overwriting prior history and applies deposit once`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, RozetDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = RozetRepository(db.rozetDao())
            repo.ensureSeeded()

            val todayAppointments = repo.observeAppointmentsForDate(PersianFormatters.todayDateKey()).first()
            assertTrue("Expected seeded today appointments", todayAppointments.isNotEmpty())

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

            val updatedAppts = repo.observeAppointmentsForDate(PersianFormatters.todayDateKey()).first()
            val updatedNiloofar = updatedAppts.first { it.appointment.id == niloofarAppt.appointment.id }
            assertEquals(AppointmentStatus.COMPLETED, updatedNiloofar.appointment.status)
            assertEquals(firstId, updatedNiloofar.appointment.depositAppliedVisitId)
        } finally {
            db.close()
        }
    }
}
