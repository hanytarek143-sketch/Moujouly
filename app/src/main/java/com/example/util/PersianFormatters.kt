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

    fun todayDateKey(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun offsetDateKey(daysOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_MONTH, daysOffset)
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun jalaliTodayFull(): String = jalaliDateLabel(daysOffset = 0, includeWeekday = true, includeYear = false)

    fun jalaliDateWithYear(daysOffset: Int = 0): String =
        jalaliDateLabel(daysOffset = daysOffset, includeWeekday = false, includeYear = true)

    fun jalaliDateLabel(
        daysOffset: Int = 0,
        includeWeekday: Boolean = false,
        includeYear: Boolean = true
    ): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_MONTH, daysOffset)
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
