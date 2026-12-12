package com.example.data.repository

import com.example.data.local.AppointmentEntity
import com.example.data.local.AppointmentStatus
import com.example.data.local.ClientEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentStatus
import com.example.data.local.RozetDao
import com.example.data.local.RozetDatabase
import com.example.data.local.VisitEntity
import com.example.util.PersianFormatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class AppointmentWithClient(
    val appointment: AppointmentEntity,
    val client: ClientEntity,
    val priorVisitCount: Int,
    val lastVisitLabel: String?
)

data class ClientSummary(
    val client: ClientEntity,
    val visitCount: Int,
    val photoCount: Int,
    val totalSpent: Long,
    val unpaidBalance: Long,
    val lastVisitDateLabel: String?,
    val latestPhotoRef: String?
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
}

data class PaymentWithClient(
    val payment: PaymentEntity,
    val clientName: String,
    val clientPhotoRef: String?
)

class RozetRepository(private val dao: RozetDao) {

    suspend fun ensureSeeded() {
        RozetDatabase.seedSampleStudioDataIfEmpty(dao)
    }

    val allClients: Flow<List<ClientEntity>> = dao.observeClients()

    val clientSummaries: Flow<List<ClientSummary>> = combine(
        dao.observeClients(),
        dao.observeAllVisits()
    ) { clients, visits ->
        val visitsByClient = visits.groupBy { it.clientId }
        clients.map { client ->
            val clientVisits = visitsByClient[client.id].orEmpty()
            val latestWithPhoto = clientVisits.firstOrNull { !it.photoRef.isNullOrBlank() }?.photoRef
                ?: client.coverPhotoRef
            ClientSummary(
                client = client,
                visitCount = clientVisits.size,
                photoCount = clientVisits.count { !it.photoRef.isNullOrBlank() },
                totalSpent = clientVisits.sumOf { it.paidAmount },
                unpaidBalance = clientVisits.sumOf { (it.totalPrice - it.paidAmount).coerceAtLeast(0L) },
                lastVisitDateLabel = clientVisits.firstOrNull()?.jalaliDateLabel,
                latestPhotoRef = latestWithPhoto
            )
        }
    }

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
            AppointmentWithClient(
                appointment = appt,
                client = client,
                priorVisitCount = clientVisits.size,
                lastVisitLabel = clientVisits.firstOrNull()?.jalaliDateLabel
            )
        }
    }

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
                totalSpent = visits.sumOf { it.paidAmount },
                unpaidBalance = visits.sumOf { (it.totalPrice - it.paidAmount).coerceAtLeast(0L) }
            )
        }
    }

    val allVisits: Flow<List<VisitEntity>> = dao.observeAllVisits()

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
    }

    suspend fun recordVisitAndPayment(
        clientId: Long,
        appointmentId: Long?,
        serviceTitle: String,
        nailFormulaNote: String,
        photoRef: String?,
        totalPrice: Long,
        paidAmount: Long,
        paymentMethod: String,
        paymentNote: String
    ): Long {
        val now = System.currentTimeMillis()
        val jalali = PersianFormatters.jalaliDateWithYear(0)
        val todayKey = PersianFormatters.todayDateKey()
        val clampedPaid = paidAmount.coerceIn(0L, totalPrice.coerceAtLeast(0L))
        val status = PaymentStatus.compute(totalPrice, clampedPaid)
        return dao.recordVisitAndPayment(
            visit = VisitEntity(
                clientId = clientId,
                appointmentId = appointmentId,
                visitDateTimestamp = now,
                jalaliDateLabel = jalali,
                serviceTitle = serviceTitle.trim(),
                nailFormulaNote = nailFormulaNote.trim(),
                photoRef = photoRef,
                totalPrice = totalPrice,
                paidAmount = clampedPaid,
                paymentMethod = paymentMethod,
                paymentStatus = status,
                createdAt = now
            ),
            dateKey = todayKey,
            paymentNote = paymentNote.trim()
        )
    }

    suspend fun addAppointment(
        clientId: Long,
        dateKey: String,
        jalaliDateLabel: String,
        timeSlot: String,
        serviceTitle: String,
        estimatedPrice: Long,
        note: String
    ): Long {
        return dao.insertAppointment(
            AppointmentEntity(
                clientId = clientId,
                dateKey = dateKey,
                jalaliDateLabel = jalaliDateLabel,
                timeSlot = timeSlot,
                serviceTitle = serviceTitle.trim(),
                estimatedPrice = estimatedPrice,
                note = note.trim(),
                status = AppointmentStatus.SCHEDULED
            )
        )
    }

    suspend fun updateAppointmentStatus(appointmentId: Long, status: String) {
        dao.updateAppointmentStatus(appointmentId, status)
    }

    suspend fun addClient(
        fullName: String,
        phone: String,
        preferredStyle: String,
        nailShape: String,
        formulaNotes: String,
        allergyNote: String,
        isVip: Boolean,
        coverPhotoRef: String?
    ): Long {
        return dao.insertClient(
            ClientEntity(
                fullName = fullName.trim(),
                phone = PersianFormatters.toPersianDigits(phone.trim()),
                preferredStyle = preferredStyle.trim().ifEmpty { "ژلیش و مانیکور" },
                nailShape = nailShape.trim().ifEmpty { "بادامی" },
                formulaNotes = formulaNotes.trim(),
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
