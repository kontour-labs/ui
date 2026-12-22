package io.kontour.ui.locale

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A short day's patterns made from a locale's full date pattern keep that
 * locale's order and words, and lose the year and then the month each with
 * what belongs to it: a unit written after it, or a separator. The full
 * patterns are CLDR's.
 */
class ShortDaysTest {

    private fun check(full: String, month: String, day: String, monthFirst: Boolean) {
        val patterns = ShortDayPatterns.fromFull(full)
        assertEquals(month, patterns.month, "the day and month, from $full")
        assertEquals(day, patterns.day, "the day alone, from $full")
        assertEquals(monthFirst, patterns.monthFirst, "whether the month comes first, in $full")
    }

    @Test fun british() = check("EEEE, d MMMM y", "EEE, d MMM", "EEE, d", monthFirst = false)

    @Test fun american() = check("EEEE, MMMM d, y", "EEE, MMM d", "EEE, d", monthFirst = true)

    @Test fun german() = check("EEEE, d. MMMM y", "EEE, d. MMM", "EEE, d.", monthFirst = false)

    @Test fun spanish() = check("EEEE, d 'de' MMMM 'de' y", "EEE, d' de 'MMM", "EEE, d", monthFirst = false)

    @Test fun japanese() = check("y年M月d日EEEE", "M月d日EEE", "d日EEE", monthFirst = true)

    @Test fun korean() = check("y년 M월 d일 EEEE", "M월 d일 EEE", "d일 EEE", monthFirst = true)

    @Test
    fun englishHasItsOwn() {
        val british = ShortDayPatterns("EEE d MMM y")
        assertEquals("EEE d MMM", british.month)
        assertEquals("EEE d", british.day)
    }
}
