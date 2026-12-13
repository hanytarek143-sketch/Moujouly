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
    version = 4,
    exportSchema = false
)
abstract class RozetDatabase : RoomDatabase() {
    abstract fun rozetDao(): RozetDao

    companion object {
        @Volatile
        private var realInstance: RozetDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE clients ADD COLUMN hairFormulaNotes TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE appointments ADD COLUMN serviceCategory TEXT NOT NULL DEFAULT 'NAIL'")
                db.execSQL("ALTER TABLE appointments ADD COLUMN depositAmount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE appointments ADD COLUMN depositMethod TEXT NOT NULL DEFAULT 'CARD_TRANSFER'")
                db.execSQL("ALTER TABLE appointments ADD COLUMN depositAppliedVisitId INTEGER")

                db.execSQL("ALTER TABLE visits ADD COLUMN serviceCategory TEXT NOT NULL DEFAULT 'NAIL'")
                db.execSQL("ALTER TABLE visits ADD COLUMN nailShape TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE visits ADD COLUMN nailBaseMaterial TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE visits ADD COLUMN nailDesignCode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE visits ADD COLUMN hairColorFormula TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE visits ADD COLUMN hairOxidantRatio TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE visits ADD COLUMN hairProcessingMinutes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE visits ADD COLUMN hairCareNote TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE visits ADD COLUMN depositApplied INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE visits ADD COLUMN clientSubmissionKey TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE visits ADD COLUMN isCompleted INTEGER NOT NULL DEFAULT 1")
                db.execSQL("UPDATE visits SET clientSubmissionKey = 'migrated-visit-' || id WHERE clientSubmissionKey = ''")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_visits_clientSubmissionKey ON visits(clientSubmissionKey)")

                db.execSQL("ALTER TABLE payments ADD COLUMN isDeposit INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Preserves 100% of existing v2 user records while enabling nullable payment.visitId,
         * payment.appointmentId, and appointment deposit receipt dates so deposits are accounted
         * on their actual received date.
         */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE appointments ADD COLUMN depositReceivedDateKey TEXT")
                db.execSQL("ALTER TABLE appointments ADD COLUMN depositReceivedJalaliLabel TEXT")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS payments_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        visitId INTEGER,
                        appointmentId INTEGER,
                        clientId INTEGER NOT NULL,
                        amount INTEGER NOT NULL,
                        method TEXT NOT NULL,
                        serviceLabel TEXT NOT NULL,
                        jalaliDateLabel TEXT NOT NULL,
                        dateKey TEXT NOT NULL,
                        note TEXT NOT NULL,
                        isDeposit INTEGER NOT NULL DEFAULT 0,
                        paidAt INTEGER NOT NULL,
                        FOREIGN KEY(clientId) REFERENCES clients(id) ON DELETE CASCADE,
                        FOREIGN KEY(visitId) REFERENCES visits(id) ON DELETE CASCADE,
                        FOREIGN KEY(appointmentId) REFERENCES appointments(id) ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO payments_new (
                        id, visitId, appointmentId, clientId, amount, method,
                        serviceLabel, jalaliDateLabel, dateKey, note, isDeposit, paidAt
                    )
                    SELECT
                        id, visitId, NULL, clientId, amount, method,
                        serviceLabel, jalaliDateLabel, dateKey, note, isDeposit, paidAt
                    FROM payments
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE payments")
                db.execSQL("ALTER TABLE payments_new RENAME TO payments")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_payments_clientId ON payments(clientId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_payments_visitId ON payments(visitId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_payments_appointmentId ON payments(appointmentId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_payments_paidAt ON payments(paidAt)")
            }
        }

        /**
         * Preserves 100% of existing v1/v2/v3 records while adding Lash Extension
         * (eye map, curl/thickness, technique, adhesive, refill due date) and
         * general beauty specialty fields (Brow, Makeup, Skincare) to visits.
         */
        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE visits ADD COLUMN lashEyeMap TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE visits ADD COLUMN lashStyleTechnique TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE visits ADD COLUMN lashCurlThickness TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE visits ADD COLUMN lashAdhesiveNote TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE visits ADD COLUMN specialtyPrimarySpec TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE visits ADD COLUMN specialtySecondarySpec TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE visits ADD COLUMN specialtyCareNote TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE visits ADD COLUMN nextRefillJalaliLabel TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE visits ADD COLUMN nextRefillDateKey TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * Persistent real studio ledger database.
         * NEVER seeded with demo data; preserves all prior versions via explicit migrations.
         */
        fun getRealInstance(context: Context): RozetDatabase {
            return realInstance ?: synchronized(this) {
                realInstance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RozetDatabase::class.java,
                    "rozet_studio.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { realInstance = it }
            }
        }

        /**
         * Completely isolated in-memory database used ONLY for Optional Demo Mode.
         * Can never leak or insert demo records into rozet_studio.db.
         */
        fun createIsolatedDemoInstance(context: Context): RozetDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                RozetDatabase::class.java
            ).build()
        }

        /**
         * Seeds demo data ONLY into an isolated demo DAO (never called on the real ledger!).
         */
        suspend fun seedDemoData(dao: RozetDao) {
            if (dao.getClientCount() > 0) return

            val now = System.currentTimeMillis()
            val dayMs = 86_400_000L
            val todayKey = PersianFormatters.todayDateKey()
            val tomorrowKey = PersianFormatters.offsetDateKey(1)
            val todayJalali = PersianFormatters.jalaliDateWithYear(0)
            val tomorrowJalali = PersianFormatters.jalaliDateWithYear(1)

            val twoDaysAgoKey = PersianFormatters.offsetDateKey(-2)
            val twoDaysAgoJalali = PersianFormatters.jalaliDateWithYear(-2)
            val oneDayAgoKey = PersianFormatters.offsetDateKey(-1)
            val oneDayAgoJalali = PersianFormatters.jalaliDateWithYear(-1)

            // 1. Niloofar Karimi (VIP) — Nail Repair with 2 prior Nail visits + 200,000 deposit received 2 DAYS AGO!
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
                    clientSubmissionKey = "demo-niloofar-nail-1"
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
                    clientSubmissionKey = "demo-niloofar-nail-2"
                ),
                paidToday = 640_000L,
                dateKey = PersianFormatters.offsetDateKey(-26),
                paymentNote = "کارت‌به‌کارت به حساب استودیو"
            )

            // 2. Mahsa Rezaei — Completed earlier today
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
                    clientSubmissionKey = "demo-mahsa-nail-1"
                ),
                paidToday = 420_000L,
                dateKey = PersianFormatters.offsetDateKey(-31),
                paymentNote = "پرداخت با دستگاه پوز"
            )

            // 3. Taraneh Sharifi (VIP) — Shared Nail + Hair Color profile + 300,000 deposit received YESTERDAY!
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
            dao.recordVisitAndPayment(
                visit = VisitEntity(
                    clientId = taranehId,
                    visitDateTimestamp = now - 28 * dayMs,
                    jalaliDateLabel = PersianFormatters.jalaliDateWithYear(-28),
                    serviceCategory = ServiceCategory.NAIL,
                    serviceTitle = "ترمیم پلی‌ژل + بیبی‌بومر شیری",
                    nailFormulaNote = "پرایمر بدون اسید + پلی‌ژل ۰۵؛ فرم بادامی کشیده",
                    nailShape = "بادامی باریک",
                    nailBaseMaterial = "پرایمر بدون اسید + پلی‌ژل ۰۵",
                    nailDesignCode = "بیبی‌بومر صورتی شیری + ۲ لایه تاپ",
                    photoRef = StudioPhotoCatalog.REF_BABY_BOOMER,
                    totalPrice = 790_000L,
                    paidAmount = 600_000L,
                    paymentMethod = PaymentMethod.CARD_TRANSFER,
                    paymentStatus = PaymentStatus.PARTIAL,
                    clientSubmissionKey = "demo-taraneh-nail-1"
                ),
                paidToday = 600_000L,
                dateKey = PersianFormatters.offsetDateKey(-28),
                paymentNote = "مانده ۱۹۰٬۰۰۰ تومان برای مراجعه بعدی"
            )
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
                    clientSubmissionKey = "demo-taraneh-hair-1"
                ),
                paidToday = 1_450_000L,
                dateKey = PersianFormatters.offsetDateKey(-16),
                paymentNote = "تسویه کامل رنگ مو"
            )

            // 4. Sara Mahmoudi — NO PRIOR HISTORY
            val saraId = dao.insertClient(
                ClientEntity(
                    fullName = "سارا محمودی",
                    phone = "۰۹۱۹۴۵۲۸۸۱۰",
                    preferredStyle = "طراحی مینیمال و ناخن کوتاه مرتب",
                    nailShape = "مربعی نرم",
                    formulaNotes = "مراجعه اول — ظاهر خیلی طبیعی و سبک",
                    isVip = false,
                    coverPhotoRef = null,
                    createdAt = now - 2 * dayMs
                )
            )

            // 5. Negar Moradi — Walk-in friendly client (no appointment today)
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
                    clientSubmissionKey = "demo-negar-nail-1"
                ),
                paidToday = 620_000L,
                dateKey = PersianFormatters.offsetDateKey(-19),
                paymentNote = "پرداخت با کارت‌خوان"
            )

            // === DEMO TODAY'S SCHEDULE ===
            val mahsaTodayApptId = dao.createAppointmentWithDeposit(
                appointment = AppointmentEntity(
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
                ),
                depositReceivedTimestamp = now - 2 * dayMs
            )
            dao.recordVisitAndPayment(
                visit = VisitEntity(
                    clientId = mahsaId,
                    appointmentId = mahsaTodayApptId,
                    visitDateTimestamp = now - 3_600_000L,
                    jalaliDateLabel = todayJalali,
                    serviceCategory = ServiceCategory.NAIL,
                    serviceTitle = "ژلیش دست + کروم رزگلد شامپاینی",
                    nailFormulaNote = "بیس نچرال ۰۸ + پودر کروم رزگلد + لاین طلایی",
                    nailShape = "بیضی کوتاه",
                    nailBaseMaterial = "بیس نچرال ۰۸",
                    nailDesignCode = "کروم رزگلد + لاین طلایی",
                    photoRef = StudioPhotoCatalog.REF_ROSE_CHROME,
                    totalPrice = 580_000L,
                    paidAmount = 580_000L,
                    paymentMethod = PaymentMethod.CARD_POS,
                    paymentStatus = PaymentStatus.PAID,
                    clientSubmissionKey = "demo-mahsa-today-1"
                ),
                paidToday = 580_000L,
                dateKey = todayKey,
                paymentNote = "تسویه کامل با کارت‌خوان"
            )

            // 11:00 Niloofar — 200,000 deposit received TWO DAYS AGO (logged under twoDaysAgoKey!)
            dao.createAppointmentWithDeposit(
                appointment = AppointmentEntity(
                    clientId = niloofarId,
                    dateKey = todayKey,
                    jalaliDateLabel = todayJalali,
                    timeSlot = "11:00",
                    serviceCategory = ServiceCategory.NAIL,
                    serviceTitle = "ترمیم لمینت + فرنچ مرواریدی",
                    estimatedPrice = 680_000L,
                    depositAmount = 200_000L,
                    depositMethod = PaymentMethod.CARD_TRANSFER,
                    depositReceivedDateKey = twoDaysAgoKey,
                    depositReceivedJalaliLabel = twoDaysAgoJalali,
                    note = "می‌خواهد این بار فرم کمی کشیده‌تر و شاین مرواریدی قوی‌تر باشد",
                    status = AppointmentStatus.IN_PROGRESS,
                    createdAt = now - 2 * dayMs
                ),
                depositReceivedTimestamp = now - 2 * dayMs
            )

            // 13:30 Taraneh — Hair Color with 300,000 deposit received YESTERDAY (logged under oneDayAgoKey!)
            dao.createAppointmentWithDeposit(
                appointment = AppointmentEntity(
                    clientId = taranehId,
                    dateKey = todayKey,
                    jalaliDateLabel = todayJalali,
                    timeSlot = "13:30",
                    serviceCategory = ServiceCategory.HAIR_COLOR,
                    serviceTitle = "ریشه‌گیری و رنگساژ کاراملی + پلکس",
                    estimatedPrice = 1_550_000L,
                    depositAmount = 300_000L,
                    depositMethod = PaymentMethod.CARD_TRANSFER,
                    depositReceivedDateKey = oneDayAgoKey,
                    depositReceivedJalaliLabel = oneDayAgoJalali,
                    note = "تکرار فرمول جلسهٔ قبلی با کمی گرمای بیشتر روی ساقه",
                    status = AppointmentStatus.SCHEDULED,
                    createdAt = now - dayMs
                ),
                depositReceivedTimestamp = now - dayMs
            )

            // 15:30 Sara Mahmoudi — NO PRIOR HISTORY
            dao.createAppointmentWithDeposit(
                appointment = AppointmentEntity(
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
                ),
                depositReceivedTimestamp = now - dayMs
            )

            // Tomorrow — Negar Hair Color with 250,000 deposit received TODAY
            dao.createAppointmentWithDeposit(
                appointment = AppointmentEntity(
                    clientId = negarId,
                    dateKey = tomorrowKey,
                    jalaliDateLabel = tomorrowJalali,
                    timeSlot = "10:30",
                    serviceCategory = ServiceCategory.HAIR_COLOR,
                    serviceTitle = "رنگ موی نسکافه‌ای + احیای سرد",
                    estimatedPrice = 1_380_000L,
                    depositAmount = 250_000L,
                    depositMethod = PaymentMethod.CARD_TRANSFER,
                    depositReceivedDateKey = todayKey,
                    depositReceivedJalaliLabel = todayJalali,
                    note = "شامپو بدون سولفات آماده باشد",
                    status = AppointmentStatus.SCHEDULED,
                    createdAt = now - 1_800_000L
                ),
                depositReceivedTimestamp = now - 1_800_000L
            )
        }
    }
}
