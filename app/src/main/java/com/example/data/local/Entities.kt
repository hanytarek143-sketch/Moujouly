package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object AppointmentStatus {
    const val SCHEDULED = "SCHEDULED"
    const val IN_PROGRESS = "IN_PROGRESS"
    const val COMPLETED = "COMPLETED"
    const val CANCELED = "CANCELED"
}

object PaymentMethod {
    const val CARD_POS = "CARD_POS"
    const val CARD_TRANSFER = "CARD_TRANSFER"
    const val CASH = "CASH"

    fun label(method: String): String = when (method) {
        CARD_POS -> "کارت‌خوان"
        CARD_TRANSFER -> "کارت‌به‌کارت"
        CASH -> "نقدی"
        else -> "کارت‌خوان"
    }
}

object PaymentStatus {
    const val PAID = "PAID"
    const val PARTIAL = "PARTIAL"
    const val UNPAID = "UNPAID"

    fun compute(total: Long, paid: Long): String = when {
        total <= 0L || paid >= total -> PAID
        paid > 0L -> PARTIAL
        else -> UNPAID
    }
}

@Entity(tableName = "clients")
data class ClientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fullName: String,
    val phone: String,
    val preferredStyle: String,
    val nailShape: String,
    val formulaNotes: String,
    val allergyNote: String = "",
    val isVip: Boolean = false,
    val coverPhotoRef: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "appointments",
    foreignKeys = [
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["clientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("clientId"), Index("dateKey")]
)
data class AppointmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val clientId: Long,
    val dateKey: String,
    val jalaliDateLabel: String,
    val timeSlot: String,
    val serviceTitle: String,
    val estimatedPrice: Long,
    val note: String = "",
    val status: String = AppointmentStatus.SCHEDULED,
    val linkedVisitId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Append-only historical visit entity.
 * Every recorded visit creates a new immutable row so prior history is never overwritten.
 */
@Entity(
    tableName = "visits",
    foreignKeys = [
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["clientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("clientId"), Index("visitDateTimestamp")]
)
data class VisitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val clientId: Long,
    val appointmentId: Long? = null,
    val visitDateTimestamp: Long,
    val jalaliDateLabel: String,
    val serviceTitle: String,
    val nailFormulaNote: String,
    val photoRef: String? = null,
    val totalPrice: Long,
    val paidAmount: Long,
    val paymentMethod: String,
    val paymentStatus: String,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Append-only payment ledger entries linked to visits and clients.
 */
@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["clientId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = VisitEntity::class,
            parentColumns = ["id"],
            childColumns = ["visitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("clientId"), Index("visitId"), Index("paidAt")]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val visitId: Long,
    val clientId: Long,
    val amount: Long,
    val method: String,
    val serviceLabel: String,
    val jalaliDateLabel: String,
    val dateKey: String,
    val note: String = "",
    val paidAt: Long = System.currentTimeMillis()
)
