package com.example.data.repository

import com.example.data.local.AppointmentEntity
import com.example.data.local.AppointmentStatus
import com.example.data.local.ClientEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentMethod
import com.example.data.local.PaymentStatus
import com.example.data.local.RozetDao
import com.example.data.local.RozetDatabase
import com.example.data.local.ServiceCategory
import com.example.data.local.VisitEntity
import com.example.util.PersianFormatters
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import java.util.UUID

data class AppointmentWithClient(
    val appointment: AppointmentEntity,
    val client: ClientEntity,
    val priorVisitCount: Int,
    val lastSameServiceVisit: VisitEntity?
)

data class ClientSummary(
    val client: ClientEntity,
    val visitCount: Int,
    val photoCount: Int,
    val totalSpent: Long,
    val unpaidBalance: Long,
    val lastVisitDateLabel: String?,
    val latestPhotoRef: String?,
    val serviceCategories: Set<String>
)

data class ClientDetail(
    val client: ClientEntity,
    val visits: List<VisitEntity>,
    val appointments: List<AppointmentEntity>,
    val payments: List<PaymentEntity>,
    val totalSpent: Long,
    val unpaidBalance: Long
) {
    val galleryItems: List<VisitEntity>
        get() = visits.filter { !it.photoRef.isNullOrBlank() }

    fun latestCompletedVisitFor(category: String): VisitEntity? =
        visits.firstOrNull { it.isCompleted && it.serviceCategory == category }

    fun activeAppointmentsForToday(todayKey: String): List<AppointmentEntity> =
        appointments.filter {
            it.dateKey == todayKey &&
                it.linkedVisitId == null &&
                (it.status == AppointmentStatus.IN_PROGRESS || it.status == AppointmentStatus.SCHEDULED)
        }

    fun activeAppointmentForToday(todayKey: String): AppointmentEntity? =
        activeAppointmentsForToday(todayKey).firstOrNull()

    fun activeAppointmentsFromDate(fromDateKey: String): List<AppointmentEntity> =
        appointments.filter {
            it.dateKey >= fromDateKey &&
                it.linkedVisitId == null &&
                (it.status == AppointmentStatus.IN_PROGRESS || it.status == AppointmentStatus.SCHEDULED)
        }.sortedWith(compareBy<AppointmentEntity> { it.dateKey }.thenBy { it.timeSlot })

    fun canceledAppointmentsWithDeposits(): List<AppointmentEntity> =
        appointments.filter {
            it.status == AppointmentStatus.CANCELED &&
                it.depositAmount > 0L &&
                it.depositAppliedVisitId == null
        }.sortedByDescending { it.dateKey }
}

data class PaymentWithClient(
    val payment: PaymentEntity,
    val clientName: String,
    val clientPhotoRef: String?
)

data class PendingDepositItem(
    val appointment: AppointmentEntity,
    val clientName: String
)

data class FreshVisitSubmission(
    val submissionKey: String = UUID.randomUUID().toString(),
    val clientId: Long,
    val appointmentId: Long? = null,
    val serviceCategory: String = ServiceCategory.NAIL,
    val serviceTitle: String,
    val generalNote: String = "",
    val nailShape: String = "",
    val nailBaseMaterial: String = "",
    val nailDesignCode: String = "",
    val hairColorFormula: String = "",
    val hairOxidantRatio: String = "",
    val hairProcessingMinutes: String = "",
    val hairCareNote: String = "",
    val lashEyeMap: String = "",
    val lashStyleTechnique: String = "",
    val lashCurlThickness: String = "",
    val lashAdhesiveNote: String = "",
    val specialtyPrimarySpec: String = "",
    val specialtySecondarySpec: String = "",
    val specialtyCareNote: String = "",
    val nextRefillJalaliLabel: String = "",
    val nextRefillDateKey: String = "",
    val photoRef: String? = null,
    val totalPrice: Long,
    val paidToday: Long,
    val paymentMethod: String = PaymentMethod.CARD_POS,
    val paymentNote: String = ""
)

class RozetRepository(
    private val dao: RozetDao,
    private val computationDispatcher: CoroutineDispatcher = Dispatchers.Default
) {

    /**
     * Only invoked on an isolated Demo Mode repository — NEVER on the real studio ledger!
     */
    suspend fun seedDemoDataIfEmpty() {
        RozetDatabase.seedDemoData(dao)
    }

    val allClients: Flow<List<ClientEntity>> = dao.observeClients().distinctUntilChanged()

    val clientSummaries: Flow<List<ClientSummary>> = combine(
        dao.observeClients(),
        dao.observeAllVisits(),
        dao.observeAllPayments()
    ) { clients, visits, payments ->
        val visitsByClient = visits.groupBy { it.clientId }
        val paymentsByClient = payments.groupBy { it.clientId }
        clients.map { client ->
            val clientVisits = visitsByClient[client.id].orEmpty()
            val clientPayments = paymentsByClient[client.id].orEmpty()
            val latestWithPhoto = clientVisits.firstOrNull { !it.photoRef.isNullOrBlank() }?.photoRef
                ?: client.coverPhotoRef
            ClientSummary(
                client = client,
                visitCount = clientVisits.size,
                photoCount = clientVisits.count { !it.photoRef.isNullOrBlank() },
                totalSpent = clientPayments.sumOf { it.amount },
                unpaidBalance = clientVisits.sumOf { (it.totalPrice - it.paidAmount).coerceAtLeast(0L) },
                lastVisitDateLabel = clientVisits.firstOrNull()?.jalaliDateLabel,
                latestPhotoRef = latestWithPhoto,
                serviceCategories = clientVisits.map { it.serviceCategory }.toSet()
            )
        }
    }.flowOn(computationDispatcher).distinctUntilChanged()

    fun observeAppointmentsForDate(dateKey: String): Flow<List<AppointmentWithClient>> = combine(
        dao.observeAppointmentsByDate(dateKey),
        dao.observeClients(),
        dao.observeAllVisits()
    ) { appointments, clients, visits ->
        val clientMap = clients.associateBy { it.id }
        val visitsByClient = visits.groupBy { it.clientId }
        appointments.mapNotNull { appt ->
            val client = clientMap[appt.clientId] ?: return@mapNotNull null
            val clientVisits = visitsByClient[client.id].orEmpty()
            val lastSameService = clientVisits.firstOrNull {
                it.isCompleted && it.serviceCategory == appt.serviceCategory
            }
            AppointmentWithClient(
                appointment = appt,
                client = client,
                priorVisitCount = clientVisits.size,
                lastSameServiceVisit = lastSameService
            )
        }
    }.flowOn(computationDispatcher).distinctUntilChanged()

    fun observeClientDetail(clientId: Long): Flow<ClientDetail?> = combine(
        dao.observeClientById(clientId),
        dao.observeVisitsByClient(clientId),
        dao.observeAllAppointments(),
        dao.observePaymentsByClient(clientId)
    ) { client, visits, allAppointments, payments ->
        if (client == null) {
            null
        } else {
            val clientAppointments = allAppointments.filter { it.clientId == clientId }
            ClientDetail(
                client = client,
                visits = visits,
                appointments = clientAppointments,
                payments = payments,
                totalSpent = payments.sumOf { it.amount },
                unpaidBalance = visits.sumOf { (it.totalPrice - it.paidAmount).coerceAtLeast(0L) }
            )
        }
    }.flowOn(computationDispatcher).distinctUntilChanged()

    val allVisits: Flow<List<VisitEntity>> = dao.observeAllVisits().distinctUntilChanged()

    val allAppointments: Flow<List<AppointmentEntity>> = dao.observeAllAppointments().distinctUntilChanged()

    val pendingDeposits: Flow<List<PendingDepositItem>> = combine(
        dao.observeAllAppointments(),
        dao.observeClients()
    ) { appointments, clients ->
        val clientMap = clients.associateBy { it.id }
        appointments
            .filter {
                it.depositAmount > 0L &&
                    it.depositAppliedVisitId == null &&
                    it.status != AppointmentStatus.CANCELED
            }
            .mapNotNull { appt ->
                val client = clientMap[appt.clientId] ?: return@mapNotNull null
                PendingDepositItem(appointment = appt, clientName = client.fullName)
            }
    }.flowOn(computationDispatcher).distinctUntilChanged()

    /**
     * Canceled appointments that still have a recorded deposit in the ledger.
     * Money is NEVER deleted or silently refunded when an appointment is canceled;
     * it stays transparently surfaced here until the specialist handles it explicitly.
     */
    val canceledDeposits: Flow<List<PendingDepositItem>> = combine(
        dao.observeAllAppointments(),
        dao.observeClients()
    ) { appointments, clients ->
        val clientMap = clients.associateBy { it.id }
        appointments
            .filter {
                it.depositAmount > 0L &&
                    it.depositAppliedVisitId == null &&
                    it.status == AppointmentStatus.CANCELED
            }
            .mapNotNull { appt ->
                val client = clientMap[appt.clientId] ?: return@mapNotNull null
                PendingDepositItem(appointment = appt, clientName = client.fullName)
            }
    }.flowOn(computationDispatcher).distinctUntilChanged()

    val paymentsWithClients: Flow<List<PaymentWithClient>> = combine(
        dao.observeAllPayments(),
        dao.observeClients()
    ) { payments, clients ->
        val clientMap = clients.associateBy { it.id }
        payments.map { payment ->
            val client = clientMap[payment.clientId]
            PaymentWithClient(
                payment = payment,
                clientName = client?.fullName ?: "مشتری",
                clientPhotoRef = client?.coverPhotoRef
            )
        }
    }.flowOn(computationDispatcher).distinctUntilChanged()

    suspend fun recordVisitAndPayment(
        submission: FreshVisitSubmission,
        visitDateKey: String = PersianFormatters.todayDateKey(),
        visitJalaliLabel: String = PersianFormatters.jalaliDateWithYear(0),
        visitTimestamp: Long = System.currentTimeMillis()
    ): Long {
        val sanitizedTotal = submission.totalPrice.coerceAtLeast(0L)
        val sanitizedPaidToday = submission.paidToday.coerceAtLeast(0L)

        val compiledSummaryNote = submission.generalNote.trim().ifBlank {
            when (submission.serviceCategory) {
                ServiceCategory.HAIR_COLOR -> listOf(
                    submission.hairColorFormula,
                    submission.hairOxidantRatio,
                    submission.hairProcessingMinutes,
                    submission.hairCareNote
                ).filter { it.isNotBlank() }.joinToString(" • ")

                ServiceCategory.LASH -> listOf(
                    submission.lashEyeMap,
                    submission.lashStyleTechnique,
                    submission.lashCurlThickness,
                    submission.lashAdhesiveNote
                ).filter { it.isNotBlank() }.joinToString(" • ")

                ServiceCategory.BROW,
                ServiceCategory.MAKEUP,
                ServiceCategory.SKINCARE -> listOf(
                    submission.specialtyPrimarySpec,
                    submission.specialtySecondarySpec,
                    submission.specialtyCareNote
                ).filter { it.isNotBlank() }.joinToString(" • ")

                else -> listOf(
                    submission.nailShape,
                    submission.nailBaseMaterial,
                    submission.nailDesignCode
                ).filter { it.isNotBlank() }.joinToString(" • ")
            }
        }

        return dao.recordVisitAndPayment(
            visit = VisitEntity(
                clientId = submission.clientId,
                appointmentId = submission.appointmentId,
                visitDateTimestamp = visitTimestamp,
                jalaliDateLabel = visitJalaliLabel,
                serviceCategory = submission.serviceCategory,
                serviceTitle = submission.serviceTitle.trim(),
                nailFormulaNote = compiledSummaryNote,
                nailShape = submission.nailShape.trim(),
                nailBaseMaterial = submission.nailBaseMaterial.trim(),
                nailDesignCode = submission.nailDesignCode.trim(),
                hairColorFormula = submission.hairColorFormula.trim(),
                hairOxidantRatio = submission.hairOxidantRatio.trim(),
                hairProcessingMinutes = submission.hairProcessingMinutes.trim(),
                hairCareNote = submission.hairCareNote.trim(),
                lashEyeMap = submission.lashEyeMap.trim(),
                lashStyleTechnique = submission.lashStyleTechnique.trim(),
                lashCurlThickness = submission.lashCurlThickness.trim(),
                lashAdhesiveNote = submission.lashAdhesiveNote.trim(),
                specialtyPrimarySpec = submission.specialtyPrimarySpec.trim(),
                specialtySecondarySpec = submission.specialtySecondarySpec.trim(),
                specialtyCareNote = submission.specialtyCareNote.trim(),
                nextRefillJalaliLabel = submission.nextRefillJalaliLabel.trim(),
                nextRefillDateKey = submission.nextRefillDateKey.trim(),
                photoRef = submission.photoRef,
                totalPrice = sanitizedTotal,
                paidAmount = sanitizedPaidToday,
                paymentMethod = submission.paymentMethod,
                paymentStatus = PaymentStatus.compute(sanitizedTotal, sanitizedPaidToday),
                clientSubmissionKey = submission.submissionKey,
                isCompleted = true,
                createdAt = visitTimestamp
            ),
            paidToday = sanitizedPaidToday,
            dateKey = visitDateKey,
            paymentNote = submission.paymentNote.trim()
        )
    }

    suspend fun addAppointment(
        clientId: Long,
        dateKey: String,
        jalaliDateLabel: String,
        timeSlot: String,
        serviceCategory: String,
        serviceTitle: String,
        estimatedPrice: Long,
        depositAmount: Long,
        depositMethod: String,
        note: String,
        depositReceivedDateKey: String = PersianFormatters.todayDateKey(),
        depositReceivedJalaliLabel: String = PersianFormatters.jalaliDateWithYear(0),
        depositReceivedTimestamp: Long = System.currentTimeMillis()
    ): Long {
        val cleanDeposit = depositAmount.coerceAtLeast(0L)
        return dao.createAppointmentWithDeposit(
            appointment = AppointmentEntity(
                clientId = clientId,
                dateKey = dateKey,
                jalaliDateLabel = jalaliDateLabel,
                timeSlot = timeSlot,
                serviceCategory = serviceCategory,
                serviceTitle = serviceTitle.trim(),
                estimatedPrice = estimatedPrice,
                depositAmount = cleanDeposit,
                depositMethod = depositMethod,
                depositReceivedDateKey = if (cleanDeposit > 0L) depositReceivedDateKey else null,
                depositReceivedJalaliLabel = if (cleanDeposit > 0L) depositReceivedJalaliLabel else null,
                note = note.trim(),
                status = AppointmentStatus.SCHEDULED
            ),
            depositReceivedTimestamp = depositReceivedTimestamp
        )
    }

    suspend fun updateAppointmentStatus(appointmentId: Long, status: String) {
        dao.updateAppointmentStatus(appointmentId, status)
    }

    /**
     * Reschedules an existing active appointment IN PLACE.
     * Preserves the exact appointment ID, linked deposit payment row, and receipt date —
     * NEVER creates a second appointment or a second deposit entry.
     */
    suspend fun rescheduleAppointment(
        appointmentId: Long,
        newDateKey: String,
        newJalaliDateLabel: String,
        newTimeSlot: String,
        newNote: String
    ) {
        val existing = dao.getAppointmentById(appointmentId)
            ?: throw IllegalStateException("نوبت مورد نظر پیدا نشد")
        if (existing.linkedVisitId != null || existing.status == AppointmentStatus.COMPLETED) {
            throw IllegalStateException("نوبت تکمیل‌شده قابل تغییر زمان نیست")
        }
        if (existing.status == AppointmentStatus.CANCELED) {
            throw IllegalStateException("نوبت لغوشده قابل جابه‌جایی نیست")
        }
        dao.rescheduleAppointment(
            appointmentId = appointmentId,
            dateKey = newDateKey,
            jalaliDateLabel = newJalaliDateLabel,
            timeSlot = newTimeSlot,
            note = newNote.trim()
        )
    }

    /**
     * Cancels an open appointment without deleting or silently refunding any recorded deposit.
     * Returns the appointment's unapplied deposit amount (0 if none) so UI can inform the user clearly.
     */
    suspend fun cancelAppointment(appointmentId: Long): Long {
        val existing = dao.getAppointmentById(appointmentId)
            ?: throw IllegalStateException("نوبت مورد نظر پیدا نشد")
        if (existing.linkedVisitId != null || existing.status == AppointmentStatus.COMPLETED) {
            throw IllegalStateException("نوبت تکمیل‌شده قابل لغو نیست")
        }
        dao.updateAppointmentStatus(appointmentId, AppointmentStatus.CANCELED)
        return if (existing.depositAmount > 0L && existing.depositAppliedVisitId == null) {
            existing.depositAmount
        } else {
            0L
        }
    }

    suspend fun findTimeSlotConflicts(
        dateKey: String,
        timeSlot: String,
        excludeAppointmentId: Long? = null
    ): List<AppointmentEntity> {
        return dao.getActiveAppointmentsAtSlot(dateKey, timeSlot)
            .filter { it.id != excludeAppointmentId }
    }

    suspend fun addClient(
        fullName: String,
        phone: String,
        preferredStyle: String,
        nailShape: String,
        formulaNotes: String,
        hairFormulaNotes: String,
        allergyNote: String,
        isVip: Boolean,
        coverPhotoRef: String? = null
    ): Long {
        return dao.insertClient(
            ClientEntity(
                fullName = fullName.trim(),
                phone = PersianFormatters.toPersianDigits(phone.trim()),
                preferredStyle = preferredStyle.trim().ifEmpty { "ترمیم ناخن و رنگ مو" },
                nailShape = nailShape.trim().ifEmpty { "بادامی متوسط" },
                formulaNotes = formulaNotes.trim(),
                hairFormulaNotes = hairFormulaNotes.trim(),
                allergyNote = allergyNote.trim(),
                isVip = isVip,
                coverPhotoRef = coverPhotoRef
            )
        )
    }

    suspend fun settleVisitBalance(
        visitId: Long,
        additionalAmount: Long,
        method: String
    ) {
        dao.settleVisitBalance(
            visitId = visitId,
            additionalAmount = additionalAmount,
            method = method,
            jalaliDateLabel = PersianFormatters.jalaliDateWithYear(0),
            dateKey = PersianFormatters.todayDateKey()
        )
    }
}
