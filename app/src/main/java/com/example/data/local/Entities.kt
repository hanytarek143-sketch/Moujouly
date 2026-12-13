package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

object ServiceCategory {
    const val NAIL = "NAIL"
    const val HAIR_COLOR = "HAIR_COLOR"
    const val LASH = "LASH"
    const val BROW = "BROW"
    const val MAKEUP = "MAKEUP"
    const val SKINCARE = "SKINCARE"

    fun label(category: String): String = when (category) {
        NAIL -> "ترمیم ناخن"
        HAIR_COLOR -> "رنگ مو"
        LASH -> "مژه و اکستنشن"
        BROW -> "ابرو و لیفت"
        MAKEUP -> "میکاپ و گریم"
        SKINCARE -> "پوست و فیشال"
        else -> "خدمات زیبایی"
    }
}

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
        total <= 0L -> PAID
        paid >= total -> PAID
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
    val hairFormulaNotes: String = "",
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
    val serviceCategory: String = ServiceCategory.NAIL,
    val serviceTitle: String,
    val estimatedPrice: Long,
    val depositAmount: Long = 0L,
    val depositMethod: String = PaymentMethod.CARD_TRANSFER,
    val depositReceivedDateKey: String? = null,
    val depositReceivedJalaliLabel: String? = null,
    val depositAppliedVisitId: Long? = null,
    val note: String = "",
    val status: String = AppointmentStatus.SCHEDULED,
    val linkedVisitId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Append-only historical visit entity shared across Nail Repair and Hair Color services.
 * Unique clientSubmissionKey guarantees rapid repeated taps never create duplicate visits.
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
    indices = [
        Index("clientId"),
        Index("visitDateTimestamp"),
        Index(value = ["clientSubmissionKey"], unique = true)
    ]
)
data class VisitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val clientId: Long,
    val appointmentId: Long? = null,
    val visitDateTimestamp: Long,
    val jalaliDateLabel: String,
    val serviceCategory: String = ServiceCategory.NAIL,
    val serviceTitle: String,
    val nailFormulaNote: String,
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
    val depositApplied: Long = 0L,
    val paidAmount: Long,
    val paymentMethod: String,
    val paymentStatus: String,
    val clientSubmissionKey: String = UUID.randomUUID().toString(),
    val isCompleted: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Append-only cash-basis payment ledger entries.
 * - Advance deposits are logged on the ACTUAL date received (visitId = null, appointmentId = apptId).
 * - When the visit is completed later, the deposit row's original dateKey/paidAt remain untouched
 *   and visitId is simply linked for traceability; ONLY today's new payment is inserted on visit day.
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
        ),
        ForeignKey(
            entity = AppointmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["appointmentId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("clientId"), Index("visitId"), Index("appointmentId"), Index("paidAt")]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val visitId: Long? = null,
    val appointmentId: Long? = null,
    val clientId: Long,
    val amount: Long,
    val method: String,
    val serviceLabel: String,
    val jalaliDateLabel: String,
    val dateKey: String,
    val note: String = "",
    val isDeposit: Boolean = false,
    val paidAt: Long = System.currentTimeMillis()
)
