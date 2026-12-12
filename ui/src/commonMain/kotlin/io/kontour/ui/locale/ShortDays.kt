package io.kontour.ui.locale

import kotlinx.datetime.LocalDate

/**
 * A day written short, with its weekday: "Mon 14 Dec", "Mon, Dec 14",
 * "12月14日月", "Mo., 14. Dez.". For a list of days, such as a
 * `MultiDatePicker`'s, where a run of days in one month writes the month once:
 * "Mon 14 and Tue 15 Dec", "12月14日月、15日火".
 *
 * Added 2026-12-12 for 0.5.11. The picker first wrote the parts itself, weekday,
 * number, then month, which is English's order and nobody else's: Japanese came
 * out "月 14 12月". Not part of [LocaleFormats], so an implementation of that
 * interface outside the library is not broken by it; one is written as English
 * writes it (see [shortDay]).
 */
internal interface ShortDays {
    /**
     * [date] with its weekday and day, its month if [month], and its year if
     * [year] (which implies the month).
     */
    fun shortDay(date: LocalDate, month: Boolean = true, year: Boolean = false): String

    /**
     * Whether the month comes before the day, "Mon, Dec 14", so a run of days
     * writes it on its first day rather than its last.
     */
    val monthBeforeDay: Boolean
}

/** [ShortDays.shortDay] in these formats, or as English writes it where they have no patterns. */
internal fun LocaleFormats.shortDay(date: LocalDate, month: Boolean = true, year: Boolean = false): String {
    if (this is ShortDays) return shortDay(date, month, year)
    val weekday = weekdayName(date.dayOfWeek, NameWidth.Abbreviated, standalone = false)
    val number = integer(date.day)
    if (!month && !year) return "$weekday $number"
    val monthName = monthName(date.month, NameWidth.Abbreviated, standalone = false)
    val months = if (year) "$monthName ${digits(date.year.toLong())}" else monthName
    return if (monthBeforeDay) "$weekday $months $number" else "$weekday $number $months"
}

/** See [ShortDays.monthBeforeDay]; from the date order where the formats have no patterns. */
internal val LocaleFormats.monthBeforeDay: Boolean
    get() = if (this is ShortDays) monthBeforeDay else conventions.dateOrder != DateOrder.DayMonthYear

/**
 * The three patterns a short day is written in, made from one with its year:
 * the locale's own if its data has one (the built-in English's), and otherwise
 * its full date pattern with the weekday and month shortened, "EEEE d MMMM y"
 * to "EEE d MMM y". The month and year are then taken out of that, each with
 * what belongs to it: a unit written after it, as in "y年", or else the
 * separator on one side.
 */
internal class ShortDayPatterns(withYear: String) {
    val year: String = withYear
    val month: String = withYear.without('y', 'u')
    val day: String = month.without('M', 'L')

    /** Whether the month's field comes before the day's in [month]. */
    val monthFirst: Boolean = month.indexOfField('M', 'L').let { it >= 0 && it < month.indexOfField('d') }

    companion object {
        /** A full date pattern with its weekday and month at their short width: "EEEE, d MMMM y" to "EEE, d MMM y". */
        fun fromFull(full: String): ShortDayPatterns = ShortDayPatterns(
            mapFields(full) { field, count ->
                when {
                    field in "Ec" && count == 4 -> field.toString().repeat(3)
                    field in "ML" && count == 4 -> field.toString().repeat(3)
                    else -> null
                }
            },
        )
    }
}

/** One piece of a pattern: a field and its width, or literal text. */
private sealed interface Piece {
    data class Field(val char: Char, val count: Int) : Piece
    data class Literal(val text: String) : Piece
}

private fun pieces(pattern: String): List<Piece> {
    val pieces = mutableListOf<Piece>()
    forEachField(
        pattern,
        literal = { text ->
            val last = pieces.lastOrNull()
            if (last is Piece.Literal) pieces[pieces.lastIndex] = Piece.Literal(last.text + text) else pieces += Piece.Literal(text)
        },
    ) { field, count -> pieces += Piece.Field(field, count) }
    return pieces
}

private fun List<Piece>.write(): String = joinToString("") { piece ->
    when (piece) {
        is Piece.Field -> piece.char.toString().repeat(piece.count)
        is Piece.Literal -> if (piece.text.any { it in 'a'..'z' || it in 'A'..'Z' || it == '\'' }) {
            "'" + piece.text.replace("'", "''") + "'"
        } else {
            piece.text
        }
    }
}

private fun String.indexOfField(vararg fields: Char): Int =
    pieces(this).filterIsInstance<Piece.Field>().indexOfFirst { it.char in fields }

/**
 * This pattern without the fields in [fields], each taking with it a unit that
 * follows it ("y年" goes whole), or else the separator after it, or before it
 * where it ends the pattern, keeping a day's ordinal dot.
 */
private fun String.without(vararg fields: Char): String {
    val pieces = pieces(this).toMutableList()
    while (true) {
        val at = pieces.indexOfFirst { it is Piece.Field && it.char in fields }
        if (at < 0) break
        val before = pieces.getOrNull(at - 1) as? Piece.Literal
        val after = pieces.getOrNull(at + 1) as? Piece.Literal
        when {
            // A unit written onto the field: 年, 월 and the like.
            after != null && after.text.first().isLetter() -> { pieces.removeAt(at + 1); pieces.removeAt(at) }
            after != null -> { pieces.removeAt(at + 1); pieces.removeAt(at) }
            before != null -> {
                pieces.removeAt(at)
                // A day's ordinal dot stays with the day: German's "14." of
                // "Mo., 14. Dez." is still "14." without the month.
                val ordinal = (pieces.getOrNull(at - 2) as? Piece.Field)?.char == 'd' && before.text.startsWith(".")
                if (ordinal) pieces[at - 1] = Piece.Literal(".") else pieces.removeAt(at - 1)
            }
            else -> pieces.removeAt(at)
        }
    }
    return pieces.write()
}
