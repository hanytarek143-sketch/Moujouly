package com.example

import com.example.util.PersianFormatters
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun persianDigitAndTomanFormatting_isCorrect() {
        assertEquals("۶۸۰٬۰۰۰ تومان", PersianFormatters.formatToman(680_000L))
        assertEquals(680_000L, PersianFormatters.parseTomanInput("۶۸۰٬۰۰۰"))
        assertEquals("۱۱:۰۰", PersianFormatters.toPersianDigits("11:00"))
    }
}
