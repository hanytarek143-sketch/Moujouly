package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.util.PersianFormatters
import com.example.util.StudioPhotoCatalog

@Database(
    entities = [
        ClientEntity::class,
        AppointmentEntity::class,
        VisitEntity::class,
        PaymentEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RozetDatabase : RoomDatabase() {
    abstract fun rozetDao(): RozetDao

    companion object {
        @Volatile
        private var instance: RozetDatabase? = null

        fun getInstance(context: Context): RozetDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RozetDatabase::class.java,
                    "rozet_studio.db"
                ).build().also { instance = it }
            }
        }

        suspend fun seedSampleStudioDataIfEmpty(dao: RozetDao) {
            if (dao.getClientCount() > 0) return

            val now = System.currentTimeMillis()
            val dayMs = 86_400_000L
            val todayKey = PersianFormatters.todayDateKey()
            val tomorrowKey = PersianFormatters.offsetDateKey(1)
            val todayJalali = PersianFormatters.jalaliDateWithYear(0)
            val tomorrowJalali = PersianFormatters.jalaliDateWithYear(1)

            // 1. Niloofar Karimi (VIP) — Today's featured upcoming client with 2 rich prior visits
            val niloofarId = dao.insertClient(
                ClientEntity(
                    fullName = "نیلوفر کریمی",
                    phone = "۰۹۱۲۳۸۴۷۲۱۹",
                    preferredStyle = "فرنچ مرواریدی و نود لطیف",
                    nailShape = "بادامی متوسط",
                    formulaNotes = "رابر بیس هلویی شماره ۱۲ + تاپ شاین بدون چربی؛ سوهان‌کشی ظریف دور کوتیکول",
                    allergyNote = "حساسیت ندارد",
                    isVip = true,
                    coverPhotoRef = StudioPhotoCatalog.REF_PEARL_FRENCH,
                    createdAt = now - 70 * dayMs
                )
            )
            dao.recordVisitAndPayment(
                visit = VisitEntity(
                    clientId = niloofarId,
                    visitDateTimestamp = now - 54 * dayMs,
                    jalaliDateLabel = PersianFormatters.jalaliDateWithYear(-54),
                    serviceTitle = "کاشت اولیه لمینت + ژلیش شیری",
                    nailFormulaNote = "بیس شیری ۰۴، قد متوسط بادامی، کوتیکول‌گیری روسی ملایم",
                    photoRef = StudioPhotoCatalog.REF_BABY_BOOMER,
                    totalPrice = 750_000L,
                    paidAmount = 750_000L,
                    paymentMethod = PaymentMethod.CARD_POS,
                    paymentStatus = PaymentStatus.PAID
                ),
                dateKey = PersianFormatters.offsetDateKey(-54),
                paymentNote = "تسویه کامل در سالن"
            )
            dao.recordVisitAndPayment(
                visit = VisitEntity(
                    clientId = niloofarId,
                    visitDateTimestamp = now - 26 * dayMs,
                    jalaliDateLabel = PersianFormatters.jalaliDateWithYear(-26),
                    serviceTitle = "ترمیم لمینت و فرنچ مرواریدی",
                    nailFormulaNote = "رابر بیس هلویی ۱۲ + خط فرنچ سفید صدفی و پودر کروم مرواریدی بسیار ملایم",
                    photoRef = StudioPhotoCatalog.REF_PEARL_FRENCH,
                    totalPrice = 640_000L,
                    paidAmount = 640_000L,
                    paymentMethod = PaymentMethod.CARD_TRANSFER,
                    paymentStatus = PaymentStatus.PAID
                ),
                dateKey = PersianFormatters.offsetDateKey(-26),
                paymentNote = "کارت‌به‌کارت به حساب استودیو"
            )

            // 2. Mahsa Rezaei — Completed appointment earlier today + 1 older visit
            val mahsaId = dao.insertClient(
                ClientEntity(
                    fullName = "مهسا رضایی",
                    phone = "۰۹۳۵۴۱۹۲۸۰۳",
                    preferredStyle = "کروم رزگلد و گلیزد دونات",
                    nailShape = "بیضی کوتاه و مرتب",
                    formulaNotes = "بیس نچرال ۰۸ + پودر کروم شامپاینی، یک لایه تاپ کوت تقویتی",
                    allergyNote = "پوست دور ناخن کمی خشک — روغن کوتیکول بادام شیرین",
                    isVip = false,
                    coverPhotoRef = StudioPhotoCatalog.REF_ROSE_CHROME,
                    createdAt = now - 48 * dayMs
                )
            )
            dao.recordVisitAndPayment(
                visit = VisitEntity(
                    clientId = mahsaId,
                    visitDateTimestamp = now - 31 * dayMs,
                    jalaliDateLabel = PersianFormatters.jalaliDateWithYear(-31),
                    serviceTitle = "مانیکور روسی و ژلیش نچرال",
                    nailFormulaNote = "بیس صورتی شیشه‌ای ۰۲ بدون طراحی اضافه",
                    photoRef = StudioPhotoCatalog.REF_PEARL_FRENCH,
                    totalPrice = 420_000L,
                    paidAmount = 420_000L,
                    paymentMethod = PaymentMethod.CARD_POS,
                    paymentStatus = PaymentStatus.PAID
                ),
                dateKey = PersianFormatters.offsetDateKey(-31),
                paymentNote = "پرداخت با دستگاه پوز"
            )

            // 3. Taraneh Sharifi (VIP) — Today afternoon appointment, has allergy note & 1 prior visit with partial balance
            val taranehId = dao.insertClient(
                ClientEntity(
                    fullName = "ترانه شریفی",
                    phone = "۰۹۱۲۷۶۰۵۴۱۱",
                    preferredStyle = "بیبی‌بومر و آمبره صورتی",
                    nailShape = "بادامی باریک",
                    formulaNotes = "پلی‌ژل صورتی کمرنگ + اسفنج آمبره سفید شیری، دو لایه تاپ براق",
                    allergyNote = "حساسیت به پرایمر اسیدی — حتماً پرایمر بدون اسید (اسیدفری) استفاده شود",
                    isVip = true,
                    coverPhotoRef = StudioPhotoCatalog.REF_BABY_BOOMER,
                    createdAt = now - 40 * dayMs
                )
            )
            dao.recordVisitAndPayment(
                visit = VisitEntity(
                    clientId = taranehId,
                    visitDateTimestamp = now - 22 * dayMs,
                    jalaliDateLabel = PersianFormatters.jalaliDateWithYear(-22),
                    serviceTitle = "ترمیم پلی‌ژل + بیبی‌بومر شیری",
                    nailFormulaNote = "پرایمر بدون اسید + پلی‌ژل ۰۵؛ فرم بادامی کشیده دقیقاً طبق سلیقه مشتری",
                    photoRef = StudioPhotoCatalog.REF_BABY_BOOMER,
                    totalPrice = 790_000L,
                    paidAmount = 600_000L,
                    paymentMethod = PaymentMethod.CARD_TRANSFER,
                    paymentStatus = PaymentStatus.PARTIAL
                ),
                dateKey = PersianFormatters.offsetDateKey(-22),
                paymentNote = "مانده ۱۹۰٬۰۰۰ تومان برای مراجعه بعدی"
            )

            // 4. Parmida Hosseini — Today late afternoon appointment
            val parmidaId = dao.insertClient(
                ClientEntity(
                    fullName = "پارمیدا حسینی",
                    phone = "۰۹۱۹۸۳۲۰۱۷۴",
                    preferredStyle = "مخملی چشم‌گربه‌ای و رنگ‌های تیره",
                    nailShape = "بیضی کلاسیک",
                    formulaNotes = "ژل چشم‌گربه‌ای آلبالویی شماره ۶۶ با مگنت استوانه‌ای برای هاله مخملی وسط ناخن",
                    allergyNote = "حساسیت ندارد",
                    isVip = false,
                    coverPhotoRef = StudioPhotoCatalog.REF_BERRY_VELVET,
                    createdAt = now - 35 * dayMs
                )
            )
            dao.recordVisitAndPayment(
                visit = VisitEntity(
                    clientId = parmidaId,
                    visitDateTimestamp = now - 24 * dayMs,
                    jalaliDateLabel = PersianFormatters.jalaliDateWithYear(-24),
                    serviceTitle = "ژلیش چشم‌گربه‌ای مخملی آلبالویی",
                    nailFormulaNote = "بیس تقویتی + ۲ لایه کت‌آی زرشکی ۶۶ + مگنت سه‌بعدی",
                    photoRef = StudioPhotoCatalog.REF_BERRY_VELVET,
                    totalPrice = 540_000L,
                    paidAmount = 540_000L,
                    paymentMethod = PaymentMethod.CASH,
                    paymentStatus = PaymentStatus.PAID
                ),
                dateKey = PersianFormatters.offsetDateKey(-24),
                paymentNote = "پرداخت نقدی"
            )

            // 5. Negar Moradi — Regular client with tomorrow's appointment
            val negarId = dao.insertClient(
                ClientEntity(
                    fullName = "نگار مرادی",
                    phone = "۰۹۱۲۵۰۹۸۳۴۲",
                    preferredStyle = "پدیکور اسپا و رنگ‌های گرم",
                    nailShape = "مربعی نرم (اسکووال)",
                    formulaNotes = "پدیکور خیس با کوکتل گل رز + ژلیش زرشکی مخملی برای پا",
                    allergyNote = "آب پدیکور ولرم باشد",
                    isVip = false,
                    coverPhotoRef = StudioPhotoCatalog.REF_BERRY_VELVET,
                    createdAt = now - 50 * dayMs
                )
            )
            dao.recordVisitAndPayment(
                visit = VisitEntity(
                    clientId = negarId,
                    visitDateTimestamp = now - 19 * dayMs,
                    jalaliDateLabel = PersianFormatters.jalaliDateWithYear(-19),
                    serviceTitle = "پدیکور VIP اسپا + ژلیش پا",
                    nailFormulaNote = "کفسابی ملایم + ماسک پارافین رز + لاک‌ژل آلبالویی تیره",
                    photoRef = StudioPhotoCatalog.REF_BERRY_VELVET,
                    totalPrice = 620_000L,
                    paidAmount = 620_000L,
                    paymentMethod = PaymentMethod.CARD_POS,
                    paymentStatus = PaymentStatus.PAID
                ),
                dateKey = PersianFormatters.offsetDateKey(-19),
                paymentNote = "پرداخت با کارت‌خوان"
            )

            // Today's Appointments!
            // 09:30 Mahsa — already completed today with a recorded visit + payment
            val mahsaTodayApptId = dao.insertAppointment(
                AppointmentEntity(
                    clientId = mahsaId,
                    dateKey = todayKey,
                    jalaliDateLabel = todayJalali,
                    timeSlot = "09:30",
                    serviceTitle = "ژلیش دست + کروم رزگلد شامپاینی",
                    estimatedPrice = 580_000L,
                    note = "خط طلایی ظریف روی انگشت حلقه",
                    status = AppointmentStatus.SCHEDULED,
                    createdAt = now - 2 * dayMs
                )
            )
            dao.recordVisitAndPayment(
                visit = VisitEntity(
                    clientId = mahsaId,
                    appointmentId = mahsaTodayApptId,
                    visitDateTimestamp = now - 3_600_000L,
                    jalaliDateLabel = todayJalali,
                    serviceTitle = "ژلیش دست + کروم رزگلد شامپاینی",
                    nailFormulaNote = "بیس نچرال ۰۸ + پودر کروم رزگلد + لاین طلایی روی دو انگشت",
                    photoRef = StudioPhotoCatalog.REF_ROSE_CHROME,
                    totalPrice = 580_000L,
                    paidAmount = 580_000L,
                    paymentMethod = PaymentMethod.CARD_POS,
                    paymentStatus = PaymentStatus.PAID
                ),
                dateKey = todayKey,
                paymentNote = "تسویه کامل با کارت‌خوان"
            )

            // 11:00 Niloofar — IN_PROGRESS / Next up hero appointment! Ready for the user to inspect & record!
            dao.insertAppointment(
                AppointmentEntity(
                    clientId = niloofarId,
                    dateKey = todayKey,
                    jalaliDateLabel = todayJalali,
                    timeSlot = "11:00",
                    serviceTitle = "ترمیم لمینت + فرنچ مرواریدی",
                    estimatedPrice = 680_000L,
                    note = "می‌خواهد این بار فرم کمی کشیده‌تر و شاین مرواریدی قوی‌تر باشد",
                    status = AppointmentStatus.IN_PROGRESS,
                    createdAt = now - 3 * dayMs
                )
            )

            // 13:30 Taraneh — Upcoming today
            dao.insertAppointment(
                AppointmentEntity(
                    clientId = taranehId,
                    dateKey = todayKey,
                    jalaliDateLabel = todayJalali,
                    timeSlot = "13:30",
                    serviceTitle = "ترمیم پلی‌ژل + بیبی‌بومر صورتی",
                    estimatedPrice = 820_000L,
                    note = "یادآوری: حتماً پرایمر بدون اسید + تسویه مانده قبلی",
                    status = AppointmentStatus.SCHEDULED,
                    createdAt = now - 2 * dayMs
                )
            )

            // 16:00 Parmida — Upcoming today
            dao.insertAppointment(
                AppointmentEntity(
                    clientId = parmidaId,
                    dateKey = todayKey,
                    jalaliDateLabel = todayJalali,
                    timeSlot = "16:00",
                    serviceTitle = "مانیکور روسی و ژلیش مخملی",
                    estimatedPrice = 560_000L,
                    note = "بین آلبالویی مخملی و رزگلد تصمیم می‌گیرد",
                    status = AppointmentStatus.SCHEDULED,
                    createdAt = now - dayMs
                )
            )

            // Tomorrow appointment for Negar
            dao.insertAppointment(
                AppointmentEntity(
                    clientId = negarId,
                    dateKey = tomorrowKey,
                    jalaliDateLabel = tomorrowJalali,
                    timeSlot = "10:30",
                    serviceTitle = "پدیکور VIP و ژلیش هم‌رنگ دست",
                    estimatedPrice = 720_000L,
                    note = "کوکتل گل رز آماده باشد",
                    status = AppointmentStatus.SCHEDULED,
                    createdAt = now - dayMs
                )
            )
        }
    }
}
