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

    @Query("SELECT * FROM clients WHERE id = :clientId LIMIT 1")
    fun observeClientById(clientId: Long): Flow<ClientEntity?>

    @Query("SELECT * FROM appointments ORDER BY dateKey ASC, timeSlot ASC")
    fun observeAllAppointments(): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments WHERE dateKey = :dateKey ORDER BY timeSlot ASC")
    fun observeAppointmentsByDate(dateKey: String): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM visits ORDER BY visitDateTimestamp DESC, id DESC")
    fun observeAllVisits(): Flow<List<VisitEntity>>

    @Query("SELECT * FROM visits WHERE clientId = :clientId ORDER BY visitDateTimestamp DESC, id DESC")
    fun observeVisitsByClient(clientId: Long): Flow<List<VisitEntity>>

    @Query("SELECT * FROM visits WHERE id = :visitId LIMIT 1")
    suspend fun getVisitById(visitId: Long): VisitEntity?

    @Query("SELECT * FROM payments ORDER BY paidAt DESC, id DESC")
    fun observeAllPayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE clientId = :clientId ORDER BY paidAt DESC, id DESC")
    fun observePaymentsByClient(clientId: Long): Flow<List<PaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertClient(client: ClientEntity): Long

    @Query("UPDATE clients SET coverPhotoRef = :photoRef WHERE id = :clientId")
    suspend fun updateClientCoverPhoto(clientId: Long, photoRef: String)

    @Query("UPDATE clients SET formulaNotes = :notes, nailShape = :nailShape, allergyNote = :allergyNote WHERE id = :clientId")
    suspend fun updateClientTechnicalNotes(
        clientId: Long,
        notes: String,
        nailShape: String,
        allergyNote: String
    )

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAppointment(appointment: AppointmentEntity): Long

    @Query("UPDATE appointments SET status = :status, linkedVisitId = :linkedVisitId WHERE id = :appointmentId")
    suspend fun updateAppointmentCompletion(
        appointmentId: Long,
        status: String,
        linkedVisitId: Long?
    )

    @Query("UPDATE appointments SET status = :status WHERE id = :appointmentId")
    suspend fun updateAppointmentStatus(appointmentId: Long, status: String)

    /**
     * Strictly uses ABORT so an existing visit row can never be accidentally overwritten.
     */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertVisit(visit: VisitEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Query("UPDATE visits SET paidAmount = :newPaidAmount, paymentStatus = :newStatus WHERE id = :visitId")
    suspend fun updateVisitPaidAmount(visitId: Long, newPaidAmount: Long, newStatus: String)

    @Transaction
    suspend fun recordVisitAndPayment(
        visit: VisitEntity,
        dateKey: String,
        paymentNote: String
    ): Long {
        val insertedVisitId = insertVisit(visit.copy(id = 0L))
        if (visit.paidAmount > 0L) {
            insertPayment(
                PaymentEntity(
                    visitId = insertedVisitId,
                    clientId = visit.clientId,
                    amount = visit.paidAmount,
                    method = visit.paymentMethod,
                    serviceLabel = visit.serviceTitle,
                    jalaliDateLabel = visit.jalaliDateLabel,
                    dateKey = dateKey,
                    note = paymentNote,
                    paidAt = visit.visitDateTimestamp
                )
            )
        }
        if (!visit.photoRef.isNullOrBlank()) {
            updateClientCoverPhoto(visit.clientId, visit.photoRef)
        }
        if (visit.appointmentId != null) {
            updateAppointmentCompletion(
                appointmentId = visit.appointmentId,
                status = AppointmentStatus.COMPLETED,
                linkedVisitId = insertedVisitId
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
        val updatedPaid = (visit.paidAmount + additionalAmount).coerceAtMost(visit.totalPrice)
        val updatedStatus = PaymentStatus.compute(visit.totalPrice, updatedPaid)
        updateVisitPaidAmount(visitId, updatedPaid, updatedStatus)
        insertPayment(
            PaymentEntity(
                visitId = visitId,
                clientId = visit.clientId,
                amount = additionalAmount,
                method = method,
                serviceLabel = "تسویه مانده • ${visit.serviceTitle}",
                jalaliDateLabel = jalaliDateLabel,
                dateKey = dateKey,
                note = "تسویه مانده مراجعه قبلی",
                paidAt = System.currentTimeMillis()
            )
        )
    }
}
