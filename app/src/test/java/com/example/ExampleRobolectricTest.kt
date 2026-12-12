package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppointmentStatus
import com.example.data.local.PaymentMethod
import com.example.data.local.RozetDatabase
import com.example.data.repository.RozetRepository
import com.example.util.PersianFormatters
import com.example.util.StudioPhotoCatalog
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
    fun `recording new visit appends without overwriting prior history`() = runBlocking {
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
            val priorVisitIds = beforeDetail.visits.map { it.id }.toSet()
            val priorVisitServices = beforeDetail.visits.map { it.serviceTitle }.toSet()
            assertEquals(2, beforeDetail.visits.size)

            repo.recordVisitAndPayment(
                clientId = niloofarAppt.client.id,
                appointmentId = niloofarAppt.appointment.id,
                serviceTitle = "ترمیم لمینت + فرنچ مرواریدی جدید",
                nailFormulaNote = "رابر بیس هلویی ۱۲ + کروم مرواریدی",
                photoRef = StudioPhotoCatalog.REF_ROSE_CHROME,
                totalPrice = 700_000L,
                paidAmount = 700_000L,
                paymentMethod = PaymentMethod.CARD_POS,
                paymentNote = "تسویه کامل"
            )

            val afterDetail = repo.observeClientDetail(niloofarAppt.client.id).first()!!
            assertEquals(3, afterDetail.visits.size)
            assertTrue(
                "All prior visits must remain intact",
                afterDetail.visits.map { it.id }.containsAll(priorVisitIds)
            )
            assertTrue(
                "All prior visit service labels must remain unchanged",
                afterDetail.visits.map { it.serviceTitle }.containsAll(priorVisitServices)
            )

            val updatedAppointments = repo.observeAppointmentsForDate(PersianFormatters.todayDateKey()).first()
            val updatedNiloofarAppt = updatedAppointments.first { it.appointment.id == niloofarAppt.appointment.id }
            assertEquals(AppointmentStatus.COMPLETED, updatedNiloofarAppt.appointment.status)
        } finally {
            db.close()
        }
    }
}
