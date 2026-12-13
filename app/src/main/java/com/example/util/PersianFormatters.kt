package com.example.util

import androidx.annotation.DrawableRes
import com.example.R
import java.util.Calendar
import java.util.Locale

object PersianFormatters {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    private val jalaliMonthNames = arrayOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )
    private val gregorianDaysInMonth = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toPersianDigits(number: Int): String = toPersianDigits(number.toString())

    fun toPersianDigits(number: Long): String = toPersianDigits(number.toString())

    fun formatNumber(number: Long): String {
        val negative = number < 0
        val digits = kotlin.math.abs(number).toString()
        val grouped = StringBuilder()
        val len = digits.length
        for (i in digits.indices) {
            grouped.append(digits[i])
            val remaining = len - 1 - i
            if (remaining > 0 && remaining % 3 == 0) {
                grouped.append('٬')
            }
        }
        val formatted = toPersianDigits(grouped.toString())
        return if (negative) "−$formatted" else formatted
    }

    fun formatToman(amount: Long): String = "${formatNumber(amount)} تومان"

    const val MAX_VALID_TOMAN = 10_000_000_000L

    fun normalizeDigitsToEnglish(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when {
                ch in '۰'..'۹' -> sb.append(('0' + (ch - '۰')))
                ch in '٠'..'٩' -> sb.append(('0' + (ch - '٠')))
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Normalizes Persian/Arabic characters (ي->ی, ك->ک, ة->ه, ZWNJ->space) and converts
     * Persian/Arabic digits to English digits so searching by name or phone works seamlessly
     * regardless of keyboard layout or digit script.
     */
    fun normalizeForSearch(input: String): String {
        if (input.isBlank()) return ""
        val sb = StringBuilder(input.length)
        var prevSpace = false
        for (ch in input.trim()) {
            val mapped = when (ch) {
                'ي', 'ى', 'ئ' -> 'ی'
                'ك' -> 'ک'
                'ة' -> 'ه'
                'أ', 'إ', 'آ' -> 'ا'
                in '۰'..'۹' -> ('0' + (ch - '۰'))
                in '٠'..'٩' -> ('0' + (ch - '٠'))
                '\u200C', '\u00A0', '-', '_', '(', ')' -> ' '
                else -> ch.lowercaseChar()
            }
            if (mapped.isWhitespace()) {
                if (!prevSpace && sb.isNotEmpty()) {
                    sb.append(' ')
                    prevSpace = true
                }
            } else {
                sb.append(mapped)
                prevSpace = false
            }
        }
        return sb.toString().trim()
    }

    /**
     * Extracts strictly digits (normalized to ASCII '0'..'9') for phone-number substring matching.
     */
    fun extractNormalizedDigits(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when {
                ch in '0'..'9' -> sb.append(ch)
                ch in '۰'..'۹' -> sb.append(('0' + (ch - '۰')))
                ch in '٠'..'٩' -> sb.append(('0' + (ch - '٠')))
            }
        }
        return sb.toString()
    }

    fun parseTomanInput(raw: String): Long {
        if (raw.isEmpty()) return 0L
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when {
                ch in '0'..'9' -> sb.append(ch)
                ch in '۰'..'۹' -> sb.append(('0' + (ch - '۰')))
                ch in '٠'..'٩' -> sb.append(('0' + (ch - '٠')))
            }
        }
        return if (sb.isEmpty()) 0L else sb.toString().toLongOrNull() ?: 0L
    }

    /**
     * Strict amount parser for form validation:
     * - Blank input -> 0L (valid empty)
     * - Contains invalid characters (letters, minus sign, symbols other than commas/spaces) -> null
     * - Exceeds realistic Toman upper bound or Long overflow -> null
     */
    fun parseStrictTomanOrNull(raw: String): Long? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return 0L
        val sb = StringBuilder(trimmed.length)
        for (ch in trimmed) {
            when {
                ch in '0'..'9' -> sb.append(ch)
                ch in '۰'..'۹' -> sb.append(('0' + (ch - '۰')))
                ch in '٠'..'٩' -> sb.append(('0' + (ch - '٠')))
                ch == ',' || ch == '٬' || ch == ' ' || ch == '_' -> Unit
                else -> return null
            }
        }
        if (sb.isEmpty()) return null
        val value = sb.toString().toLongOrNull() ?: return null
        if (value < 0L || value > MAX_VALID_TOMAN) return null
        return value
    }

    /**
     * Parses a user-entered 24h time string (Persian, Arabic, or English digits; e.g. "۱۴:۱۵", "9:5", "1830")
     * into canonical "HH:mm" format, or returns null if invalid.
     */
    fun normalizeTimeSlotOrNull(raw: String): String? {
        val normalized = normalizeDigitsToEnglish(raw.trim())
            .replace('٫', ':')
            .replace('.', ':')
            .replace(' ', ':')
        if (normalized.isEmpty()) return null
        val parts = if (':' in normalized) {
            normalized.split(':').filter { it.isNotEmpty() }
        } else if (normalized.length == 4 && normalized.all { it.isDigit() }) {
            listOf(normalized.substring(0, 2), normalized.substring(2, 4))
        } else if (normalized.length in 1..2 && normalized.all { it.isDigit() }) {
            listOf(normalized, "00")
        } else {
            return null
        }
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return String.format(Locale.US, "%02d:%02d", hour, minute)
    }

    /**
     * Testable clock source for date calculations. Defaults to [System.currentTimeMillis].
     */
    internal var clockNowMillisProvider: () -> Long = { System.currentTimeMillis() }

    private fun currentCalendar(): Calendar = Calendar.getInstance().apply {
        timeInMillis = clockNowMillisProvider()
    }

    private fun calendarForDateKeyOrNull(dateKey: String): Calendar? {
        val parts = dateKey.split('-')
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        return Calendar.getInstance().apply {
            isLenient = false
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m - 1)
            set(Calendar.DAY_OF_MONTH, d)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.takeIf { cal ->
            runCatching { cal.timeInMillis }.isSuccess
        }
    }

    private fun formatCalendarDateKey(cal: Calendar): String = String.format(
        Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )

    fun todayDateKey(): String = formatCalendarDateKey(currentCalendar())

    fun offsetDateKey(daysOffset: Int): String {
        val cal = currentCalendar()
        cal.add(Calendar.DAY_OF_MONTH, daysOffset)
        return formatCalendarDateKey(cal)
    }

    fun offsetDateKeyFrom(baseDateKey: String, daysOffset: Int): String {
        val cal = calendarForDateKeyOrNull(baseDateKey) ?: currentCalendar()
        cal.add(Calendar.DAY_OF_MONTH, daysOffset)
        return formatCalendarDateKey(cal)
    }

    /**
     * Milliseconds remaining until the next local midnight (+250ms buffer) so UI can refresh
     * "today" cleanly without shifting any user-selected concrete date.
     */
    fun millisUntilNextLocalMidnight(): Long {
        val now = currentCalendar()
        val nextMidnight = (now.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 250)
        }
        return (nextMidnight.timeInMillis - now.timeInMillis).coerceAtLeast(1_000L)
    }

    fun dateKeyFromJalali(jy: Int, jm: Int, jd: Int): String {
        val (gy, gm, gd) = jalaliToGregorian(jy, jm, jd)
        return String.format(Locale.US, "%04d-%02d-%02d", gy, gm, gd)
    }

    fun jalaliPartsFromDateKey(dateKey: String): Triple<Int, Int, Int>? {
        val cal = calendarForDateKeyOrNull(dateKey) ?: return null
        return gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun dayDiffBetweenDateKeys(fromDateKey: String, toDateKey: String): Int? {
        val fromCal = calendarForDateKeyOrNull(fromDateKey) ?: return null
        val toCal = calendarForDateKeyOrNull(toDateKey) ?: return null
        val diffMs = toCal.timeInMillis - fromCal.timeInMillis
        return kotlin.math.round(diffMs.toDouble() / 86_400_000.0).toInt()
    }

    /**
     * Converts a canonical "YYYY-MM-DD" dateKey back into a daysOffset relative to today.
     */
    fun dayOffsetFromDateKey(dateKey: String): Int? =
        dayDiffBetweenDateKeys(fromDateKey = todayDateKey(), toDateKey = dateKey)

    fun relativeDayTitle(daysOffset: Int): String = when (daysOffset) {
        0 -> "امروز"
        1 -> "فردا"
        2 -> "پس‌فردا"
        -1 -> "دیروز"
        else -> jalaliDateLabel(daysOffset = daysOffset, includeWeekday = false, includeYear = false)
    }

    fun relativeDayTitleForDateKey(
        dateKey: String,
        referenceTodayKey: String = todayDateKey()
    ): String {
        val diff = dayDiffBetweenDateKeys(referenceTodayKey, dateKey)
        return when (diff) {
            0 -> "امروز"
            1 -> "فردا"
            2 -> "پس‌فردا"
            -1 -> "دیروز"
            else -> {
                val targetYear = jalaliPartsFromDateKey(dateKey)?.first
                val todayYear = jalaliPartsFromDateKey(referenceTodayKey)?.first
                jalaliDateLabelForDateKey(
                    dateKey = dateKey,
                    includeWeekday = false,
                    includeYear = targetYear != null && todayYear != null && targetYear != todayYear
                )
            }
        }
    }

    fun jalaliPartsForOffset(daysOffset: Int): Triple<Int, Int, Int> {
        val cal = currentCalendar()
        cal.add(Calendar.DAY_OF_MONTH, daysOffset)
        return gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun jalaliMonthName(jm: Int): String = jalaliMonthNames[(jm - 1).coerceIn(0, 11)]

    fun jalaliMonthLength(jy: Int, jm: Int): Int = when (jm) {
        in 1..6 -> 31
        in 7..11 -> 30
        12 -> if (isJalaliLeapYear(jy)) 30 else 29
        else -> 30
    }

    /**
     * Converts a Jalali date (jy, jm, jd) to daysOffset relative to today.
     */
    fun dayOffsetFromJalali(jy: Int, jm: Int, jd: Int): Int {
        val targetDateKey = dateKeyFromJalali(jy, jm, jd)
        return dayDiffBetweenDateKeys(todayDateKey(), targetDateKey) ?: 0
    }

    /**
     * Returns Persian weekday column index (0 = شنبه ... 6 = جمعه) for a given Jalali date.
     */
    fun persianWeekdayIndex(jy: Int, jm: Int, jd: Int): Int {
        val (gy, gm, gd) = jalaliToGregorian(jy, jm, jd)
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, gy)
            set(Calendar.MONTH, gm - 1)
            set(Calendar.DAY_OF_MONTH, gd)
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }
    }

    fun jalaliTodayFull(): String = jalaliDateLabel(daysOffset = 0, includeWeekday = true, includeYear = false)

    fun jalaliDateWithYear(daysOffset: Int = 0): String =
        jalaliDateLabel(daysOffset = daysOffset, includeWeekday = false, includeYear = true)

    fun jalaliDateWithYearForDateKey(dateKey: String): String =
        jalaliDateLabelForDateKey(dateKey = dateKey, includeWeekday = false, includeYear = true)

    fun jalaliDateLabelForDateKey(
        dateKey: String,
        includeWeekday: Boolean = false,
        includeYear: Boolean = true
    ): String {
        val cal = calendarForDateKeyOrNull(dateKey) ?: currentCalendar()
        return formatCalendarJalaliLabel(cal, includeWeekday = includeWeekday, includeYear = includeYear)
    }

    fun jalaliDateLabel(
        daysOffset: Int = 0,
        includeWeekday: Boolean = false,
        includeYear: Boolean = true
    ): String {
        val cal = currentCalendar()
        cal.add(Calendar.DAY_OF_MONTH, daysOffset)
        return formatCalendarJalaliLabel(cal, includeWeekday = includeWeekday, includeYear = includeYear)
    }

    private fun formatCalendarJalaliLabel(
        cal: Calendar,
        includeWeekday: Boolean,
        includeYear: Boolean
    ): String {
        val gy = cal.get(Calendar.YEAR)
        val gm = cal.get(Calendar.MONTH) + 1
        val gd = cal.get(Calendar.DAY_OF_MONTH)
        val (jy, jm, jd) = gregorianToJalali(gy, gm, gd)

        val weekday = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> "شنبه"
            Calendar.SUNDAY -> "یکشنبه"
            Calendar.MONDAY -> "دوشنبه"
            Calendar.TUESDAY -> "سه‌شنبه"
            Calendar.WEDNESDAY -> "چهارشنبه"
            Calendar.THURSDAY -> "پنج‌شنبه"
            Calendar.FRIDAY -> "جمعه"
            else -> ""
        }

        val monthName = jalaliMonthNames[(jm - 1).coerceIn(0, 11)]
        val dayStr = toPersianDigits(jd)
        val yearStr = toPersianDigits(jy)
        return buildString {
            if (includeWeekday) {
                append(weekday)
                append(" ")
            }
            append(dayStr)
            append(" ")
            append(monthName)
            if (includeYear) {
                append(" ")
                append(yearStr)
            }
        }
    }

    private fun isJalaliLeapYear(jy: Int): Boolean {
        val (gy1, gm1, gd1) = jalaliToGregorian(jy, 12, 29)
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, gy1)
            set(Calendar.MONTH, gm1 - 1)
            set(Calendar.DAY_OF_MONTH, gd1)
            add(Calendar.DAY_OF_MONTH, 1)
        }
        val (ny, nm, nd) = gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        return ny == jy && nm == 12 && nd == 30
    }

    private fun jalaliToGregorian(jyIn: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        val jy = jyIn + 1595
        var days = -355668 + (365 * jy) + ((jy / 33) * 8) + (((jy % 33) + 3) / 4) + jd +
            if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * (--days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val isGregLeap = (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
        val salA = intArrayOf(0, 31, if (isGregLeap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 1
        while (gm <= 12 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }

    private fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gregorianDaysInMonth[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return Triple(jy, jm, jd)
    }
}

data class StudioSamplePhoto(
    val ref: String,
    val title: String,
    @DrawableRes val drawableRes: Int
)

object StudioPhotoCatalog {
    const val REF_PEARL_FRENCH = "drawable:pearl_french"
    const val REF_ROSE_CHROME = "drawable:rose_chrome"
    const val REF_BABY_BOOMER = "drawable:baby_boomer"
    const val REF_BERRY_VELVET = "drawable:berry_velvet"

    val bundledSamples: List<StudioSamplePhoto> = listOf(
        StudioSamplePhoto(
            ref = REF_PEARL_FRENCH,
            title = "فرنچ مرواریدی",
            drawableRes = R.drawable.img_nail_pearl_french_1797071765769
        ),
        StudioSamplePhoto(
            ref = REF_ROSE_CHROME,
            title = "کروم رزگلد",
            drawableRes = R.drawable.img_nail_rose_chrome_1797071766552
        ),
        StudioSamplePhoto(
            ref = REF_BABY_BOOMER,
            title = "بیبی‌بومر شیری",
            drawableRes = R.drawable.img_nail_baby_boomer_1797071767979
        ),
        StudioSamplePhoto(
            ref = REF_BERRY_VELVET,
            title = "مخملی آلبالویی",
            drawableRes = R.drawable.img_nail_berry_velvet_1797071766581
        )
    )

    @DrawableRes
    fun resolveDrawableOrNull(photoRef: String?): Int? {
        return when (photoRef) {
            REF_PEARL_FRENCH -> R.drawable.img_nail_pearl_french_1797071765769
            REF_ROSE_CHROME -> R.drawable.img_nail_rose_chrome_1797071766552
            REF_BABY_BOOMER -> R.drawable.img_nail_baby_boomer_1797071767979
            REF_BERRY_VELVET -> R.drawable.img_nail_berry_velvet_1797071766581
            else -> null
        }
    }
}
