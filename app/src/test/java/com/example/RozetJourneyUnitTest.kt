package com.example

import com.example.data.local.AppointmentEntity
import com.example.data.local.AppointmentStatus
import com.example.data.local.ClientEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentMethod
import com.example.data.local.PaymentStatus
import com.example.data.local.RozetDao
import com.example.data.local.ServiceCategory
import com.example.data.local.VisitEntity
import com.example.data.repository.FreshVisitSubmission
import com.example.data.repository.RozetRepository
import com.example.util.PersianFormatters
import com.example.util.PrivatePhotoStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * End-to-end JVM verification of all 4 core Rozet Studio journeys using real
 * RozetRepository + real RozetDao transactional logic:
 * 1. Nail Repair (with prior session reference + single-use deposit)
 * 2. Hair Color (shared client profile returning same-service reference + unpaid partial flow)
 * 3. Client with NO prior history + Walk-in client with NO appointment
 * 4. Repeat/double submission idempotency (no duplicate visits, payments, or double-counted deposits)
 * 5. Private photo file persistence across restarts
 */
class RozetJourneyUnitTest {

    @Test
    fun nailRepair_priorReference_singleUseDeposit_and_historyPreserved() = runBlocking {
        val dao = InMemoryRozetDao()
        val repo = RozetRepository(dao)
        repo.ensureSeeded()

        val todayAppts = repo.observeAppointmentsForDate(PersianFormatters.todayDateKey()).first()
        val niloofarAppt = todayAppts.first { it.client.fullName == "نیلوفر کریمی" }
        assertEquals(ServiceCategory.NAIL, niloofarAppt.appointment.serviceCategory)
        assertEquals(200_000L, niloofarAppt.appointment.depositAmount)
        assertNotNull(niloofarAppt.lastSameServiceVisit)

        val beforeDetail = repo.observeClientDetail(niloofarAppt.client.id).first()!!
        assertEquals(2, beforeDetail.visits.size)
        val priorIds = beforeDetail.visits.map { it.id }.toSet()

        // Record new Nail visit: total 700,000; deposit 200,000 applied once; paidToday 500,000
        val newVisitId = repo.recordVisitAndPayment(
            FreshVisitSubmission(
                submissionKey = "nail-submit-1",
                clientId = niloofarAppt.client.id,
                appointmentId = niloofarAppt.appointment.id,
                serviceCategory = ServiceCategory.NAIL,
                serviceTitle = "ترمیم لمینت + فرنچ مرواریدی",
                nailShape = "بادامی متوسط",
                nailBaseMaterial = "رابر بیس هلویی ۱۲ + لمینت",
                nailDesignCode = "فرنچ سفید صدفی + کروم مرواریدی",
                photoRef = null, // Prior photo was reference only; not auto-copied
                totalPrice = 700_000L,
                paidToday = 500_000L,
                paymentMethod = PaymentMethod.CARD_POS
            )
        )

        val afterDetail = repo.observeClientDetail(niloofarAppt.client.id).first()!!
        assertEquals(3, afterDetail.visits.size)
        assertTrue(afterDetail.visits.map { it.id }.containsAll(priorIds))

        val createdVisit = afterDetail.visits.first { it.id == newVisitId }
        assertEquals(200_000L, createdVisit.depositApplied)
        assertEquals(700_000L, createdVisit.paidAmount)
        assertEquals(PaymentStatus.PAID, createdVisit.paymentStatus)
        assertNull(createdVisit.photoRef)

        // Deposit payment + today's payment should total 700,000 for this visit
        val visitPayments = afterDetail.payments.filter { it.visitId == newVisitId }
        assertEquals(2, visitPayments.size)
        assertEquals(200_000L, visitPayments.first { it.isDeposit }.amount)
        assertEquals(500_000L, visitPayments.first { !it.isDeposit }.amount)

        // Attempting to submit AGAIN for the same appointment (even with a new key) must NOT
        // duplicate the visit or apply the deposit a second time
        val retryId = repo.recordVisitAndPayment(
            FreshVisitSubmission(
                submissionKey = "nail-submit-second-attempt-different-key",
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
        assertEquals(2, repo.observeClientDetail(niloofarAppt.client.id).first()!!.payments.count { it.visitId == newVisitId })
    }

    @Test
    fun hairColor_sharedProfile_selectsSameServiceReference_and_doesNotDefaultFullPayment() = runBlocking {
        val dao = InMemoryRozetDao()
        val repo = RozetRepository(dao)
        repo.ensureSeeded()

        val todayAppts = repo.observeAppointmentsForDate(PersianFormatters.todayDateKey()).first()
        val taranehHairAppt = todayAppts.first { it.client.fullName == "ترانه شریفی" }
        assertEquals(ServiceCategory.HAIR_COLOR, taranehHairAppt.appointment.serviceCategory)
        assertEquals(300_000L, taranehHairAppt.appointment.depositAmount)

        val detailBefore = repo.observeClientDetail(taranehHairAppt.client.id).first()!!
        val lastNail = detailBefore.latestCompletedVisitFor(ServiceCategory.NAIL)
        val lastHair = detailBefore.latestCompletedVisitFor(ServiceCategory.HAIR_COLOR)
        assertNotNull(lastNail)
        assertNotNull(lastHair)
        assertTrue(lastHair!!.hairColorFormula.contains("۷.۱"))
        assertTrue(lastNail!!.nailShape.contains("بادامی"))

        // Submit Hair Color visit with paidToday = 0 (user did NOT pay today; only 300,000 deposit applies)
        val hairVisitId = repo.recordVisitAndPayment(
            FreshVisitSubmission(
                submissionKey = "hair-submit-1",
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

        val detailAfter = repo.observeClientDetail(taranehHairAppt.client.id).first()!!
        assertEquals(3, detailAfter.visits.size) // 1 prior Nail + 1 prior Hair + 1 new Hair
        val newHair = detailAfter.visits.first { it.id == hairVisitId }
        assertEquals(300_000L, newHair.depositApplied)
        assertEquals(300_000L, newHair.paidAmount)
        assertEquals(PaymentStatus.PARTIAL, newHair.paymentStatus)
        assertEquals(1_250_000L, newHair.totalPrice - newHair.paidAmount)
        // Only the deposit payment row should exist for this visit (0 paidToday creates no 0-amount payment)
        val newHairPayments = detailAfter.payments.filter { it.visitId == hairVisitId }
        assertEquals(1, newHairPayments.size)
        assertTrue(newHairPayments.first().isDeposit)
    }

    @Test
    fun noPriorHistory_and_walkInWithoutAppointment_and_rapidDoubleTapIdempotency() = runBlocking {
        val dao = InMemoryRozetDao()
        val repo = RozetRepository(dao)
        repo.ensureSeeded()

        // 1. Sara Mahmoudi — 0 prior visits
        val clients = repo.allClients.first()
        val sara = clients.first { it.fullName == "سارا محمودی" }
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
            appointmentId = null, // Works cleanly even without appointment
            serviceCategory = ServiceCategory.NAIL,
            serviceTitle = "مانیکور روسی و لمینت طبیعی",
            nailShape = "مربعی نرم",
            nailBaseMaterial = "لمینت شفاف",
            photoRef = tempPrivatePhoto.absolutePath,
            totalPrice = 520_000L,
            paidToday = 520_000L,
            paymentMethod = PaymentMethod.CARD_TRANSFER
        )

        // Rapid triple-tap with identical submissionKey must produce strictly 1 visit & 1 payment
        val id1 = repo.recordVisitAndPayment(saraSubmission)
        val id2 = repo.recordVisitAndPayment(saraSubmission)
        val id3 = repo.recordVisitAndPayment(saraSubmission)
        assertEquals(id1, id2)
        assertEquals(id2, id3)

        val saraAfter = repo.observeClientDetail(sara.id).first()!!
        assertEquals(1, saraAfter.visits.size)
        assertEquals(1, saraAfter.payments.size)

        // Private photo path persists and resolves cleanly after "app restart"
        val storedRef = saraAfter.visits.first().photoRef
        assertTrue(PrivatePhotoStorage.isPrivateStoredPath(storedRef))
        val resolvedFile = PrivatePhotoStorage.resolvePrivateFileOrNull(storedRef)
        assertNotNull(resolvedFile)
        assertEquals(tempPrivatePhoto.absolutePath, resolvedFile!!.absolutePath)
    }

    /**
     * Faithful in-memory Room DAO backing the real default transaction methods on RozetDao.
     */
    private class InMemoryRozetDao : RozetDao {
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

        override suspend fun insertClient(client: ClientEntity): Long {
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

        override suspend fun insertVisit(visit: VisitEntity): Long {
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
