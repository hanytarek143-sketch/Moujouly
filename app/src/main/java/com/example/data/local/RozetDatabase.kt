package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.util.PersianFormatters
import com.example.util.StudioPhotoCatalog

@Database(
    entities = [
        ClientEntity::class,
        AppointmentEntity::class,
        VisitEntity::class,
        PaymentEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class RozetDatabase : RoomDatabase() {
    abstract fun rozetDao(): RozetDao

    companion object {
        @Volatile
        private var instance: RozetDatabase? = null

        /**
         * Preserves 100% of existing client, appointment, visit, and payment rows
         * when upgrading from schema v1 to v2.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE clients ADD COLUMN hairFormulaNotes TEXT NOT NULL DEFAULT ''"
                )

                db.execSQL(
                    "ALTER TABLE appointments ADD COLUMN serviceCategory TEXT NOT NULL DEFAULT 'NAIL'"
                )
                db.execSQL(
                    "ALTER TABLE appointments ADD COLUMN depositAmount INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE appointments ADD COLUMN depositMethod TEXT NOT NULL DEFAULT 'CARD_TRANSFER'"
                )
                db.execSQL(
                    "ALTER TABLE appointments ADD COLUMN depositAppliedVisitId INTEGER"
                )

                db.execSQL(
                    "ALTER TABLE visits ADD COLUMN serviceCategory TEXT NOT NULL DEFAULT 'NAIL'"
                )
                db.execSQL(
                    "ALTER TABLE visits ADD COLUMN nailShape TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE visits ADD COLUMN nailBaseMaterial TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE visits ADD COLUMN nailDesignCode TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE visits ADD COLUMN hairColorFormula TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE visits ADD COLUMN hairOxidantRatio TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE visits ADD COLUMN hairProcessingMinutes TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE visits ADD COLUMN hairCareNote TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE visits ADD COLUMN depositApplied INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE visits ADD COLUMN clientSubmissionKey TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE visits ADD COLUMN isCompleted INTEGER NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    "UPDATE visits SET clientSubmissionKey = 'migrated-visit-' || id WHERE clientSubmissionKey = ''"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_visits_clientSubmissionKey ON visits(clientSubmissionKey)"
                )

                db.execSQL(
                    "ALTER TABLE payments ADD COLUMN isDeposit INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        fun getInstance(context: Context): RozetDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RozetDatabase::class.java,
                    "rozet_studio.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }

        /**
         * Seeds full realistic demo data on first install, and non-destructively enriches
         * upgraded databases so Nail, Hair Color, Deposit, and No-History journeys are all testable
         * without touching any existing user records.
         */
        suspend fun seedSampleStudioDataIfEmpty(dao: RozetDao) {
            val now = System.currentTimeMillis()
            val dayMs = 86_400_000L
            val todayKey = PersianFormatters.todayDateKey()
            val tomorrowKey = PersianFormatters.offsetDateKey(1)
            val todayJalali = PersianFormatters.jalaliDateWithYear(0)
            val tomorrowJalali = PersianFormatters.jalaliDateWithYear(1)

            if (dao.getClientCount() == 0) {
                // 1. Niloofar Karimi (VIP) — Nail Repair with 2 prior Nail visits + today's deposit (200,000)
                val niloofarId = dao.insertClient(
                    ClientEntity(
                        fullName = "نیلوفر کریمی",
                        phone = "۰۹۱۲۳۸۴۷۲۱۹",
                        preferredStyle = "فرنچ مرواریدی و نود لطیف",
                        nailShape = "بادامی متوسط",
                        formulaNotes = "رابر بیس هلویی شماره ۱۲ + تاپ شاین بدون چربی؛ سوهان‌کشی ظریف دور کوتیکول",
                        hairFormulaNotes = "",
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
                        serviceCategory = ServiceCategory.NAIL,
                        serviceTitle = "کاشت اولیه لمینت + ژلیش شیری",
                        nailFormulaNote = "بیس شیری ۰۴، قد متوسط بادامی، کوتیکول‌گیری روسی ملایم",
                        nailShape = "بادامی متوسط",
                        nailBaseMaterial = "لمینت + رابر بیس شیری ۰۴",
                        nailDesignCode = "ژلیش شیری ساده بدون کروم",
                        photoRef = StudioPhotoCatalog.REF_BABY_BOOMER,
                        totalPrice = 750_000L,
                        paidAmount = 750_000L,
                        paymentMethod = PaymentMethod.CARD_POS,
                        paymentStatus = PaymentStatus.PAID,
                        clientSubmissionKey = "seed-niloofar-nail-1"
                    ),
                    paidToday = 750_000L,
                    dateKey = PersianFormatters.offsetDateKey(-54),
                    paymentNote = "تسویه کامل در سالن"
                )
                dao.recordVisitAndPayment(
                    visit = VisitEntity(
                        clientId = niloofarId,
                        visitDateTimestamp = now - 26 * dayMs,
                        jalaliDateLabel = PersianFormatters.jalaliDateWithYear(-26),
                        serviceCategory = ServiceCategory.NAIL,
                        serviceTitle = "ترمیم لمینت و فرنچ مرواریدی",
                        nailFormulaNote = "رابر بیس هلویی ۱۲ + خط فرنچ سفید صدفی و پودر کروم مرواریدی بسیار ملایم",
                        nailShape = "بادامی متوسط",
                        nailBaseMaterial = "رابر بیس هلویی ۱۲ + لمینت",
                        nailDesignCode = "فرنچ سفید صدفی + کروم مرواریدی",
                        photoRef = StudioPhotoCatalog.REF_PEARL_FRENCH,
                        totalPrice = 640_000L,
                        paidAmount = 640_000L,
                        paymentMethod = PaymentMethod.CARD_TRANSFER,
                        paymentStatus = PaymentStatus.PAID,
                        clientSubmissionKey = "seed-niloofar-nail-2"
                    ),
                    paidToday = 640_000L,
                    dateKey = PersianFormatters.offsetDateKey(-26),
                    paymentNote = "کارت‌به‌کارت به حساب استودیو"
                )

                // 2. Mahsa Rezaei — Completed Nail appointment earlier today + 1 older visit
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
                        serviceCategory = ServiceCategory.NAIL,
                        serviceTitle = "مانیکور روسی و ژلیش نچرال",
                        nailFormulaNote = "بیس صورتی شیشه‌ای ۰۲ بدون طراحی اضافه",
                        nailShape = "بیضی کوتاه",
                        nailBaseMaterial = "بیس صورتی شیشه‌ای ۰۲",
                        nailDesignCode = "ژلیش نچرال براق",
                        photoRef = StudioPhotoCatalog.REF_PEARL_FRENCH,
                        totalPrice = 420_000L,
                        paidAmount = 420_000L,
                        paymentMethod = PaymentMethod.CARD_POS,
                        paymentStatus = PaymentStatus.PAID,
                        clientSubmissionKey = "seed-mahsa-nail-1"
                    ),
                    paidToday = 420_000L,
                    dateKey = PersianFormatters.offsetDateKey(-31),
                    paymentNote = "پرداخت با دستگاه پوز"
                )

                // 3. Taraneh Sharifi (VIP) — SHARED PROFILE: both Nail Repair AND Hair Color!
                val taranehId = dao.insertClient(
                    ClientEntity(
                        fullName = "ترانه شریفی",
                        phone = "۰۹۱۲۷۶۰۵۴۱۱",
                        preferredStyle = "بیبی‌بومر ناخن و رنگساژ کاراملی مو",
                        nailShape = "بادامی باریک",
                        formulaNotes = "پلی‌ژل صورتی کمرنگ + اسفنج آمبره سفید شیری، دو لایه تاپ براق",
                        hairFormulaNotes = "پایه ۷.۱ دودی + ۸.۳ طلایی (۲ به ۱) با اکسیدان ۶٪ و پلکس شماره ۱",
                        allergyNote = "حساسیت به پرایمر اسیدی — برای ناخن اسیدفری و برای مو محافظ کف سر",
                        isVip = true,
                        coverPhotoRef = StudioPhotoCatalog.REF_BABY_BOOMER,
                        createdAt = now - 45 * dayMs
                    )
                )
                // Taraneh prior Nail visit (with unpaid balance)
                dao.recordVisitAndPayment(
                    visit = VisitEntity(
                        clientId = taranehId,
                        visitDateTimestamp = now - 28 * dayMs,
                        jalaliDateLabel = PersianFormatters.jalaliDateWithYear(-28),
                        serviceCategory = ServiceCategory.NAIL,
                        serviceTitle = "ترمیم پلی‌ژل + بیبی‌بومر شیری",
                        nailFormulaNote = "پرایمر بدون اسید + پلی‌ژل ۰۵؛ فرم بادامی کشیده دقیقاً طبق سلیقه مشتری",
                        nailShape = "بادامی باریک",
                        nailBaseMaterial = "پرایمر بدون اسید + پلی‌ژل ۰۵",
                        nailDesignCode = "بیبی‌بومر صورتی شیری + ۲ لایه تاپ",
                        photoRef = StudioPhotoCatalog.REF_BABY_BOOMER,
                        totalPrice = 790_000L,
                        paidAmount = 600_000L,
                        paymentMethod = PaymentMethod.CARD_TRANSFER,
                        paymentStatus = PaymentStatus.PARTIAL,
                        clientSubmissionKey = "seed-taraneh-nail-1"
                    ),
                    paidToday = 600_000L,
                    dateKey = PersianFormatters.offsetDateKey(-28),
                    paymentNote = "مانده ۱۹۰٬۰۰۰ تومان برای مراجعه بعدی"
                )
                // Taraneh prior Hair Color visit!
                dao.recordVisitAndPayment(
                    visit = VisitEntity(
                        clientId = taranehId,
                        visitDateTimestamp = now - 16 * dayMs,
                        jalaliDateLabel = PersianFormatters.jalaliDateWithYear(-16),
                        serviceCategory = ServiceCategory.HAIR_COLOR,
                        serviceTitle = "رنگساژ کاراملی عسلی + اولاپلکس",
                        nailFormulaNote = "ریشه طبیعی پایه ۵، ساقه دکلره ۸؛ محافظ کف سر و پلکس شماره ۱ اضافه شد",
                        hairColorFormula = "۷.۱ دودی (۳۰ گرم) + ۸.۳ طلایی (۱۵ گرم) + واریاسیون بنفش ۲ سانت",
                        hairOxidantRatio = "اکسیدان ۶٪ • نسبت ۱ به ۱.۵",
                        hairProcessingMinutes = "۳۵ دقیقه",
                        hairCareNote = "اولاپلکس شماره ۱ در کاسه + ماسک تثبیت رنگ در سرشور",
                        photoRef = StudioPhotoCatalog.REF_ROSE_CHROME,
                        totalPrice = 1_450_000L,
                        paidAmount = 1_450_000L,
                        paymentMethod = PaymentMethod.CARD_POS,
                        paymentStatus = PaymentStatus.PAID,
                        clientSubmissionKey = "seed-taraneh-hair-1"
                    ),
                    paidToday = 1_450_000L,
                    dateKey = PersianFormatters.offsetDateKey(-16),
                    paymentNote = "تسویه کامل رنگ مو"
                )

                // 4. Sara Mahmoudi — NO PRIOR HISTORY (0 visits!) with today's appointment
                val saraId = dao.insertClient(
                    ClientEntity(
                        fullName = "سارا محمودی",
                        phone = "۰۹۱۹۴۵۲۸۸۱۰",
                        preferredStyle = "طراحی مینیمال و ناخن کوتاه مرتب",
                        nailShape = "مربعی نرم",
                        formulaNotes = "مراجعه اول — ترجیح می‌دهد ظاهر خیلی طبیعی و سبک باشد",
                        hairFormulaNotes = "",
                        allergyNote = "",
                        isVip = false,
                        coverPhotoRef = null,
                        createdAt = now - 2 * dayMs
                    )
                )

                // 5. Parmida Hosseini — Regular Nail client
                val parmidaId = dao.insertClient(
                    ClientEntity(
                        fullName = "پارمیدا حسینی",
                        phone = "۰۹۱۹۸۳۲۰۱۷۴",
                        preferredStyle = "مخملی چشم‌گربه‌ای و رنگ‌های تیره",
                        nailShape = "بیضی کلاسیک",
                        formulaNotes = "ژل چشم‌گربه‌ای آلبالویی شماره ۶۶ با مگنت استوانه‌ای",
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
                        serviceCategory = ServiceCategory.NAIL,
                        serviceTitle = "ژلیش چشم‌گربه‌ای مخملی آلبالویی",
                        nailFormulaNote = "بیس تقویتی + ۲ لایه کت‌آی زرشکی ۶۶ + مگنت سه‌بعدی",
                        nailShape = "بیضی کلاسیک",
                        nailBaseMaterial = "بیس تقویتی نچرال",
                        nailDesignCode = "کت‌آی زرشکی ۶۶ مخملی",
                        photoRef = StudioPhotoCatalog.REF_BERRY_VELVET,
                        totalPrice = 540_000L,
                        paidAmount = 540_000L,
                        paymentMethod = PaymentMethod.CASH,
                        paymentStatus = PaymentStatus.PAID,
                        clientSubmissionKey = "seed-parmida-nail-1"
                    ),
                    paidToday = 540_000L,
                    dateKey = PersianFormatters.offsetDateKey(-24),
                    paymentNote = "پرداخت نقدی"
                )

                // 6. Negar Moradi — Walk-in friendly client (no appointment today, has tomorrow appt)
                val negarId = dao.insertClient(
                    ClientEntity(
                        fullName = "نگار مرادی",
                        phone = "۰۹۱۲۵۰۹۸۳۴۲",
                        preferredStyle = "پدیکور اسپا و رنگ موی نسکافه‌ای",
                        nailShape = "مربعی نرم (اسکووال)",
                        formulaNotes = "پدیکور خیس با کوکتل گل رز + ژلیش زرشکی مخملی",
                        hairFormulaNotes = "نسکافه‌ای ۶.۷ + بژ ۷.۳ با اکسیدان ۶٪",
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
                        serviceCategory = ServiceCategory.NAIL,
                        serviceTitle = "پدیکور VIP اسپا + ژلیش پا",
                        nailFormulaNote = "کفسابی ملایم + ماسک پارافین رز + لاک‌ژل آلبالویی تیره",
                        nailShape = "مربعی نرم",
                        nailBaseMaterial = "بیس تقویتی پا",
                        nailDesignCode = "لاک‌ژل آلبالویی تیره",
                        photoRef = StudioPhotoCatalog.REF_BERRY_VELVET,
                        totalPrice = 620_000L,
                        paidAmount = 620_000L,
                        paymentMethod = PaymentMethod.CARD_POS,
                        paymentStatus = PaymentStatus.PAID,
                        clientSubmissionKey = "seed-negar-nail-1"
                    ),
                    paidToday = 620_000L,
                    dateKey = PersianFormatters.offsetDateKey(-19),
                    paymentNote = "پرداخت با کارت‌خوان"
                )

                // === TODAY'S SCHEDULE ===
                // 09:30 Mahsa — completed earlier today
                val mahsaTodayApptId = dao.insertAppointment(
                    AppointmentEntity(
                        clientId = mahsaId,
                        dateKey = todayKey,
                        jalaliDateLabel = todayJalali,
                        timeSlot = "09:30",
                        serviceCategory = ServiceCategory.NAIL,
                        serviceTitle = "ژلیش دست + کروم رزگلد شامپاینی",
                        estimatedPrice = 580_000L,
                        depositAmount = 0L,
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
                        serviceCategory = ServiceCategory.NAIL,
                        serviceTitle = "ژلیش دست + کروم رزگلد شامپاینی",
                        nailFormulaNote = "بیس نچرال ۰۸ + پودر کروم رزگلد + لاین طلایی روی دو انگشت",
                        nailShape = "بیضی کوتاه",
                        nailBaseMaterial = "بیس نچرال ۰۸",
                        nailDesignCode = "کروم رزگلد + لاین طلایی",
                        photoRef = StudioPhotoCatalog.REF_ROSE_CHROME,
                        totalPrice = 580_000L,
                        paidAmount = 580_000L,
                        paymentMethod = PaymentMethod.CARD_POS,
                        paymentStatus = PaymentStatus.PAID,
                        clientSubmissionKey = "seed-mahsa-today-1"
                    ),
                    paidToday = 580_000L,
                    dateKey = todayKey,
                    paymentNote = "تسویه کامل با کارت‌خوان"
                )

                // 11:00 Niloofar — IN_PROGRESS Hero Nail appointment WITH 200,000 DEPOSIT!
                dao.insertAppointment(
                    AppointmentEntity(
                        clientId = niloofarId,
                        dateKey = todayKey,
                        jalaliDateLabel = todayJalali,
                        timeSlot = "11:00",
                        serviceCategory = ServiceCategory.NAIL,
                        serviceTitle = "ترمیم لمینت + فرنچ مرواریدی",
                        estimatedPrice = 680_000L,
                        depositAmount = 200_000L,
                        depositMethod = PaymentMethod.CARD_TRANSFER,
                        note = "می‌خواهد این بار فرم کمی کشیده‌تر و شاین مرواریدی قوی‌تر باشد",
                        status = AppointmentStatus.IN_PROGRESS,
                        createdAt = now - 3 * dayMs
                    )
                )

                // 13:30 Taraneh — HAIR COLOR appointment WITH 300,000 DEPOSIT!
                dao.insertAppointment(
                    AppointmentEntity(
                        clientId = taranehId,
                        dateKey = todayKey,
                        jalaliDateLabel = todayJalali,
                        timeSlot = "13:30",
                        serviceCategory = ServiceCategory.HAIR_COLOR,
                        serviceTitle = "ریشه‌گیری و رنگساژ کاراملی + پلکس",
                        estimatedPrice = 1_550_000L,
                        depositAmount = 300_000L,
                        depositMethod = PaymentMethod.CARD_TRANSFER,
                        note = "تکرار فرمول جلسهٔ قبلی با کمی گرمای بیشتر روی ساقه",
                        status = AppointmentStatus.SCHEDULED,
                        createdAt = now - 2 * dayMs
                    )
                )

                // 15:30 Sara Mahmoudi — NO PRIOR HISTORY appointment!
                dao.insertAppointment(
                    AppointmentEntity(
                        clientId = saraId,
                        dateKey = todayKey,
                        jalaliDateLabel = todayJalali,
                        timeSlot = "15:30",
                        serviceCategory = ServiceCategory.NAIL,
                        serviceTitle = "مانیکور روسی و لمینت طبیعی",
                        estimatedPrice = 520_000L,
                        depositAmount = 0L,
                        note = "مشتری جدید (بدون سابقه قبلی)",
                        status = AppointmentStatus.SCHEDULED,
                        createdAt = now - dayMs
                    )
                )

                // 17:15 Parmida — Upcoming Nail
                dao.insertAppointment(
                    AppointmentEntity(
                        clientId = parmidaId,
                        dateKey = todayKey,
                        jalaliDateLabel = todayJalali,
                        timeSlot = "17:15",
                        serviceCategory = ServiceCategory.NAIL,
                        serviceTitle = "ژلیش چشم‌گربه‌ای مخملی",
                        estimatedPrice = 560_000L,
                        depositAmount = 0L,
                        note = "بین آلبالویی مخملی و رزگلد تصمیم می‌گیرد",
                        status = AppointmentStatus.SCHEDULED,
                        createdAt = now - dayMs
                    )
                )

                // Tomorrow — Negar Hair Color
                dao.insertAppointment(
                    AppointmentEntity(
                        clientId = negarId,
                        dateKey = tomorrowKey,
                        jalaliDateLabel = tomorrowJalali,
                        timeSlot = "10:30",
                        serviceCategory = ServiceCategory.HAIR_COLOR,
                        serviceTitle = "رنگ موی نسکافه‌ای + احیای سرد",
                        estimatedPrice = 1_380_000L,
                        depositAmount = 250_000L,
                        depositMethod = PaymentMethod.CARD_TRANSFER,
                        note = "شامپو بدون سولفات آماده باشد",
                        status = AppointmentStatus.SCHEDULED,
                        createdAt = now - dayMs
                    )
                )
            } else {
                // Non-destructive enrichment for databases migrated from v1 so new journeys are testable
                val taraneh = dao.getClientByName("ترانه شریفی")
                if (taraneh != null && dao.countVisitsByClientAndCategory(taraneh.id, ServiceCategory.HAIR_COLOR) == 0) {
                    dao.updateClientHairFormula(
                        taraneh.id,
                        "پایه ۷.۱ دودی + ۸.۳ طلایی (۲ به ۱) با اکسیدان ۶٪ و پلکس شماره ۱"
                    )
                    dao.recordVisitAndPayment(
                        visit = VisitEntity(
                            clientId = taraneh.id,
                            visitDateTimestamp = now - 16 * dayMs,
                            jalaliDateLabel = PersianFormatters.jalaliDateWithYear(-16),
                            serviceCategory = ServiceCategory.HAIR_COLOR,
                            serviceTitle = "رنگساژ کاراملی عسلی + اولاپلکس",
                            nailFormulaNote = "ریشه طبیعی پایه ۵، ساقه دکلره ۸؛ محافظ کف سر و پلکس شماره ۱",
                            hairColorFormula = "۷.۱ دودی (۳۰ گرم) + ۸.۳ طلایی (۱۵ گرم) + واریاسیون بنفش ۲ سانت",
                            hairOxidantRatio = "اکسیدان ۶٪ • نسبت ۱ به ۱.۵",
                            hairProcessingMinutes = "۳۵ دقیقه",
                            hairCareNote = "اولاپلکس شماره ۱ در کاسه + ماسک تثبیت رنگ",
                            photoRef = StudioPhotoCatalog.REF_ROSE_CHROME,
                            totalPrice = 1_450_000L,
                            paidAmount = 1_450_000L,
                            paymentMethod = PaymentMethod.CARD_POS,
                            paymentStatus = PaymentStatus.PAID,
                            clientSubmissionKey = "upgrade-taraneh-hair-1"
                        ),
                        paidToday = 1_450_000L,
                        dateKey = PersianFormatters.offsetDateKey(-16),
                        paymentNote = "تسویه کامل رنگ مو"
                    )
                }

                if (dao.getClientByName("سارا محمودی") == null) {
                    val saraId = dao.insertClient(
                        ClientEntity(
                            fullName = "سارا محمودی",
                            phone = "۰۹۱۹۴۵۲۸۸۱۰",
                            preferredStyle = "طراحی مینیمال و ناخن کوتاه مرتب",
                            nailShape = "مربعی نرم",
                            formulaNotes = "مراجعه اول — ظاهر طبیعی و سبک",
                            isVip = false,
                            coverPhotoRef = null,
                            createdAt = now - dayMs
                        )
                    )
                    dao.insertAppointment(
                        AppointmentEntity(
                            clientId = saraId,
                            dateKey = todayKey,
                            jalaliDateLabel = todayJalali,
                            timeSlot = "15:30",
                            serviceCategory = ServiceCategory.NAIL,
                            serviceTitle = "مانیکور روسی و لمینت طبیعی",
                            estimatedPrice = 520_000L,
                            depositAmount = 0L,
                            note = "مشتری جدید (بدون سابقه قبلی)",
                            status = AppointmentStatus.SCHEDULED,
                            createdAt = now - dayMs
                        )
                    )
                }
            }
        }
    }
}
