package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface RozetDao {

    @Query("SELECT * FROM clients ORDER BY isVip DESC, fullName ASC")
    fun observeClients(): Flow<List<ClientEntity>>

    @Query("SELECT COUNT(*) FROM clients")
    suspend fun getClientCount(): Int

    @Query("SELECT * FROM clients WHERE fullName = :fullName LIMIT 1")
    suspend fun getClientByName(fullName: String): ClientEntity?

    @Query("SELECT * FROM clients WHERE id = :clientId LIMIT 1")
    fun observeClientById(clientId: Long): Flow<ClientEntity?>

    @Query("SELECT * FROM appointments ORDER BY dateKey ASC, timeSlot ASC")
    fun observeAllAppointments(): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments WHERE dateKey = :dateKey ORDER BY timeSlot ASC")
    fun observeAppointmentsByDate(dateKey: String): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments WHERE id = :appointmentId LIMIT 1")
    suspend fun getAppointmentById(appointmentId: Long): AppointmentEntity?

    @Query("SELECT * FROM visits ORDER BY visitDateTimestamp DESC, id DESC")
    fun observeAllVisits(): Flow<List<VisitEntity>>

    @Query("SELECT * FROM visits WHERE clientId = :clientId ORDER BY visitDateTimestamp DESC, id DESC")
    fun observeVisitsByClient(clientId: Long): Flow<List<VisitEntity>>

    @Query(
        "SELECT * FROM visits WHERE clientId = :clientId AND serviceCategory = :serviceCategory " +
            "AND isCompleted = 1 ORDER BY visitDateTimestamp DESC, id DESC LIMIT 1"
    )
    suspend fun getLatestCompletedVisitForService(
        clientId: Long,
        serviceCategory: String
    ): VisitEntity?

    @Query(
        "SELECT * FROM visits WHERE clientId = :clientId AND serviceCategory = :serviceCategory " +
            "AND isCompleted = 1 ORDER BY visitDateTimestamp DESC, id DESC LIMIT 1"
    )
    fun observeLatestCompletedVisitForService(
        clientId: Long,
        serviceCategory: String
    ): Flow<VisitEntity?>

    @Query("SELECT * FROM visits WHERE id = :visitId LIMIT 1")
    suspend fun getVisitById(visitId: Long): VisitEntity?

    @Query("SELECT * FROM visits WHERE clientSubmissionKey = :submissionKey LIMIT 1")
    suspend fun getVisitBySubmissionKey(submissionKey: String): VisitEntity?

    @Query("SELECT COUNT(*) FROM visits WHERE clientId = :clientId AND serviceCategory = :serviceCategory")
    suspend fun countVisitsByClientAndCategory(clientId: Long, serviceCategory: String): Int

    @Query("SELECT * FROM payments ORDER BY paidAt DESC, id DESC")
    fun observeAllPayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE clientId = :clientId ORDER BY paidAt DESC, id DESC")
    fun observePaymentsByClient(clientId: Long): Flow<List<PaymentEntity>>

    @Query("SELECT COUNT(*) FROM payments WHERE appointmentId = :appointmentId AND isDeposit = 1")
    suspend fun countDepositPaymentsForAppointment(appointmentId: Long): Int

    @Query("UPDATE payments SET visitId = :visitId WHERE appointmentId = :appointmentId AND isDeposit = 1 AND visitId IS NULL")
    suspend fun linkDepositPaymentToVisit(appointmentId: Long, visitId: Long)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertClient(client: ClientEntity): Long

    @Query("UPDATE clients SET coverPhotoRef = :photoRef WHERE id = :clientId")
    suspend fun updateClientCoverPhoto(clientId: Long, photoRef: String)

    @Query("UPDATE clients SET hairFormulaNotes = :hairFormulaNotes WHERE id = :clientId")
    suspend fun updateClientHairFormula(clientId: Long, hairFormulaNotes: String)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAppointment(appointment: AppointmentEntity): Long

    @Query(
        "UPDATE appointments SET status = :status, linkedVisitId = :linkedVisitId, " +
            "depositAppliedVisitId = :depositAppliedVisitId WHERE id = :appointmentId"
    )
    suspend fun updateAppointmentCompletionWithDeposit(
        appointmentId: Long,
        status: String,
        linkedVisitId: Long?,
        depositAppliedVisitId: Long?
    )

    @Query("UPDATE appointments SET status = :status WHERE id = :appointmentId")
    suspend fun updateAppointmentStatus(appointmentId: Long, status: String)

    @Query(
        "UPDATE appointments SET dateKey = :dateKey, jalaliDateLabel = :jalaliDateLabel, " +
            "timeSlot = :timeSlot, note = :note WHERE id = :appointmentId AND linkedVisitId IS NULL"
    )
    suspend fun rescheduleAppointment(
        appointmentId: Long,
        dateKey: String,
        jalaliDateLabel: String,
        timeSlot: String,
        note: String
    )

    @Query(
        "SELECT * FROM appointments WHERE dateKey = :dateKey AND timeSlot = :timeSlot " +
            "AND status IN ('SCHEDULED', 'IN_PROGRESS')"
    )
    suspend fun getActiveAppointmentsAtSlot(
        dateKey: String,
        timeSlot: String
    ): List<AppointmentEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertVisit(visit: VisitEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Query("UPDATE visits SET paidAmount = :newPaidAmount, paymentStatus = :newStatus WHERE id = :visitId")
    suspend fun updateVisitPaidAmount(visitId: Long, newPaidAmount: Long, newStatus: String)

    /**
     * Books an appointment and, if a deposit was received, immediately logs the deposit
     * in the payments ledger under its ACTUAL receipt date (never deferred to visit day).
     */
    @Transaction
    suspend fun createAppointmentWithDeposit(
        appointment: AppointmentEntity,
        depositReceivedTimestamp: Long
    ): Long {
        val insertedApptId = insertAppointment(appointment.copy(id = 0L))
        if (appointment.depositAmount > 0L) {
            val receivedDateKey = appointment.depositReceivedDateKey ?: appointment.dateKey
            val receivedJalali = appointment.depositReceivedJalaliLabel ?: appointment.jalaliDateLabel
            insertPayment(
                PaymentEntity(
                    visitId = null,
                    appointmentId = insertedApptId,
                    clientId = appointment.clientId,
                    amount = appointment.depositAmount,
                    method = appointment.depositMethod,
                    serviceLabel = "بیعانهٔ نوبت • ${appointment.serviceTitle}",
                    jalaliDateLabel = receivedJalali,
                    dateKey = receivedDateKey,
                    note = "دریافت بیعانه به تاریخ واقعی پرداخت",
                    isDeposit = true,
                    paidAt = depositReceivedTimestamp
                )
            )
        }
        return insertedApptId
    }

    /**
     * Cash-basis, idempotent visit & payment recording:
     * 1. Guards against duplicate taps via unique clientSubmissionKey.
     * 2. Guards against duplicate recording for the same appointment via linkedVisitId.
     * 3. Deducts an appointment's deposit from remaining balance STRICTLY ONCE without
     *    re-recording it as revenue of today's visit date! The original deposit payment
     *    keeps its real receipt date and is simply linked to this visitId.
     * 4. Logs ONLY today's newly received payment (paidToday) under today's dateKey.
     */
    @Transaction
    suspend fun recordVisitAndPayment(
        visit: VisitEntity,
        paidToday: Long,
        dateKey: String,
        paymentNote: String
    ): Long {
        val existingByKey = getVisitBySubmissionKey(visit.clientSubmissionKey)
        if (existingByKey != null) {
            return existingByKey.id
        }

        val rawLinkedAppt = visit.appointmentId?.let { getAppointmentById(it) }
        val linkedAppt = rawLinkedAppt?.takeIf {
            it.clientId == visit.clientId && it.serviceCategory == visit.serviceCategory
        }
        if (linkedAppt?.linkedVisitId != null) {
            return linkedAppt.linkedVisitId
        }

        val appliedDeposit = if (
            linkedAppt != null &&
            linkedAppt.depositAmount > 0L &&
            linkedAppt.depositAppliedVisitId == null
        ) {
            linkedAppt.depositAmount
        } else {
            0L
        }

        val sanitizedPaidToday = paidToday.coerceAtLeast(0L)
        val totalCredited = appliedDeposit + sanitizedPaidToday
        val computedStatus = PaymentStatus.compute(visit.totalPrice, totalCredited)

        val insertedVisitId = insertVisit(
            visit.copy(
                id = 0L,
                appointmentId = linkedAppt?.id,
                depositApplied = appliedDeposit,
                paidAmount = totalCredited,
                paymentStatus = computedStatus,
                isCompleted = true
            )
        )

        if (appliedDeposit > 0L && linkedAppt != null) {
            val existingDepositRows = countDepositPaymentsForAppointment(linkedAppt.id)
            if (existingDepositRows > 0) {
                // Keep original deposit receipt date untouched; link visitId for traceability only
                linkDepositPaymentToVisit(linkedAppt.id, insertedVisitId)
            } else {
                // Defensive fallback only for legacy appointments missing a prior deposit ledger row
                val originalDateKey = linkedAppt.depositReceivedDateKey ?: linkedAppt.dateKey
                val originalJalali = linkedAppt.depositReceivedJalaliLabel ?: linkedAppt.jalaliDateLabel
                insertPayment(
                    PaymentEntity(
                        visitId = insertedVisitId,
                        appointmentId = linkedAppt.id,
                        clientId = visit.clientId,
                        amount = appliedDeposit,
                        method = linkedAppt.depositMethod,
                        serviceLabel = "بیعانهٔ نوبت • ${visit.serviceTitle}",
                        jalaliDateLabel = originalJalali,
                        dateKey = originalDateKey,
                        note = "بیعانهٔ ثبت‌شدهٔ نوبت",
                        isDeposit = true,
                        paidAt = linkedAppt.createdAt
                    )
                )
            }
        }

        if (sanitizedPaidToday > 0L) {
            insertPayment(
                PaymentEntity(
                    visitId = insertedVisitId,
                    appointmentId = linkedAppt?.id,
                    clientId = visit.clientId,
                    amount = sanitizedPaidToday,
                    method = visit.paymentMethod,
                    serviceLabel = visit.serviceTitle,
                    jalaliDateLabel = visit.jalaliDateLabel,
                    dateKey = dateKey,
                    note = paymentNote,
                    isDeposit = false,
                    paidAt = visit.visitDateTimestamp
                )
            )
        }

        if (!visit.photoRef.isNullOrBlank()) {
            updateClientCoverPhoto(visit.clientId, visit.photoRef)
        }

        if (linkedAppt != null) {
            updateAppointmentCompletionWithDeposit(
                appointmentId = linkedAppt.id,
                status = AppointmentStatus.COMPLETED,
                linkedVisitId = insertedVisitId,
                depositAppliedVisitId = if (appliedDeposit > 0L) insertedVisitId else linkedAppt.depositAppliedVisitId
            )
        }

        return insertedVisitId
    }

    @Transaction
    suspend fun settleVisitBalance(
        visitId: Long,
        additionalAmount: Long,
        method: String,
        jalaliDateLabel: String,
        dateKey: String
    ) {
        val visit = getVisitById(visitId) ?: return
        if (additionalAmount <= 0L) return
        val remaining = (visit.totalPrice - visit.paidAmount).coerceAtLeast(0L)
        if (remaining == 0L) return
        val applied = additionalAmount.coerceAtMost(remaining)
        val updatedPaid = visit.paidAmount + applied
        val updatedStatus = PaymentStatus.compute(visit.totalPrice, updatedPaid)
        updateVisitPaidAmount(visitId, updatedPaid, updatedStatus)
        insertPayment(
            PaymentEntity(
                visitId = visitId,
                appointmentId = visit.appointmentId,
                clientId = visit.clientId,
                amount = applied,
                method = method,
                serviceLabel = "تسویه مانده • ${visit.serviceTitle}",
                jalaliDateLabel = jalaliDateLabel,
                dateKey = dateKey,
                note = "تسویه مانده مراجعه قبلی",
                isDeposit = false,
                paidAt = System.currentTimeMillis()
            )
        )
    }
}
