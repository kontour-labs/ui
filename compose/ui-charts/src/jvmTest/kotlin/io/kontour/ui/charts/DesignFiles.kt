package io.kontour.ui.charts

import java.io.File

/**
 * A file of the repository's `design/`, which both libraries are made from, as
 * maps, lists and scalars.
 *
 * Read with thirty lines rather than a library: the files are the repository's
 * own, and this module's tests have no JSON reader on their classpath. A copy of
 * `:ui`'s, which its tests keep to themselves.
 */
internal fun design(path: String): Map<String, Any?> {
    val folder = generateSequence(File("").absoluteFile) { it.parentFile }
        .map { File(it, "design") }
        .firstOrNull { File(it, "tokens").isDirectory }
        ?: error("no design/ above ${File("").absolutePath}")
    return JsonReader(File(folder, path).readText()).read().entries()
}

/** This value as a JSON object, without its comments. */
@Suppress("UNCHECKED_CAST")
internal fun Any?.entries(): Map<String, Any?> = (this as Map<String, Any?>) - "\$comment"

@Suppress("UNCHECKED_CAST")
internal fun <T> Any?.items(): List<T> = this as List<T>

private class JsonReader(private val text: String) {
    private var at = 0

    fun read(): Any? {
        val token = next()
        return when (token) {
            '{' -> buildMap {
                while (peek() != '}') {
                    val key = read() as String
                    check(next() == ':')
                    put(key, read())
                    if (peek() == ',') at++
                }
                at++
            }
            '[' -> buildList {
                while (peek() != ']') {
                    add(read())
                    if (peek() == ',') at++
                }
                at++
            }
            '"' -> string()
            else -> {
                val word = text.substring(at - 1).takeWhile { it.isLetterOrDigit() || it in "+-." }
                at += word.length - 1
                if (word == "null") null else word.toBooleanStrictOrNull() ?: word.toDouble()
            }
        }
    }

    private fun peek(): Char {
        while (text[at].isWhitespace()) at++
        return text[at]
    }

    private fun next(): Char = peek().also { at++ }

    private fun string(): String = buildString {
        while (text[at] != '"') {
            if (text[at] != '\\') {
                append(text[at++])
                continue
            }
            when (val escaped = text[at + 1]) {
                'n' -> append('\n')
                't' -> append('\t')
                'u' -> append(text.substring(at + 2, at + 6).toInt(16).toChar()).also { at += 4 }
                else -> append(escaped)
            }
            at += 2
        }
        at++
    }
}
