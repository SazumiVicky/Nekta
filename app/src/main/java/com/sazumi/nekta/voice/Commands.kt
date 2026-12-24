package com.sazumi.nekta.voice

import java.util.Locale
import kotlin.math.max
import kotlin.math.min

enum class Direction { Up, Down, Left, Right }

sealed class Command {
    data class Open(val sazumi_name: String) : Command()
    data class Scroll(val sazumi_direction: Direction) : Command()
    data class TapNumber(val sazumi_number: Int) : Command()
    data class ClickText(val sazumi_text: String) : Command()
    data class Type(val sazumi_text: String) : Command()
    data class Volume(val sazumi_up: Boolean) : Command()
    data object Back : Command()
    data object Home : Command()
    data object Recent : Command()
    data object ShowNumbers : Command()
    data object HideNumbers : Command()
    data object ClearText : Command()
    data object Stop : Command()
}

private val sazumi_symbols = Regex("[^\\p{L}\\p{N}]+")
private val sazumi_spaces = Regex("\\s+")

private val sazumi_phrases: Map<String, Command> = buildMap {
    listOf("kembali", "back", "go back").forEach { put(it, Command.Back) }
    listOf("beranda", "ke beranda", "layar utama", "home", "go home").forEach { put(it, Command.Home) }
    listOf("aplikasi terakhir", "aplikasi terbaru", "recent", "recents", "recent apps")
        .forEach { put(it, Command.Recent) }
    listOf("tampilkan nomor", "tampilkan angka", "show numbers", "show number")
        .forEach { put(it, Command.ShowNumbers) }
    listOf("sembunyikan nomor", "sembunyikan angka", "hide numbers", "hide number")
        .forEach { put(it, Command.HideNumbers) }
    listOf("hapus teks", "hapus tulisan", "clear text").forEach { put(it, Command.ClearText) }
    listOf("naikkan suara", "naikan suara", "besarkan suara", "naikkan volume", "naikan volume", "volume up")
        .forEach { put(it, Command.Volume(true)) }
    listOf("turunkan suara", "kecilkan suara", "turunkan volume", "volume down")
        .forEach { put(it, Command.Volume(false)) }
    listOf("berhenti", "stop", "stop nekta", "tutup nekta").forEach { put(it, Command.Stop) }
}

private val sazumi_directions = mapOf(
    "atas" to Direction.Up, "up" to Direction.Up,
    "bawah" to Direction.Down, "down" to Direction.Down,
    "kiri" to Direction.Left, "left" to Direction.Left,
    "kanan" to Direction.Right, "right" to Direction.Right
)

fun cleanText(sazumi_text: String): String =
    sazumi_text.lowercase(Locale.ROOT).replace(sazumi_symbols, " ").trim()

fun parseCommand(sazumi_text: String): Command? {
    val sazumi_words = cleanText(sazumi_text).split(" ").filter { it.isNotEmpty() }
    if (sazumi_words.isEmpty()) return null
    sazumi_phrases[sazumi_words.joinToString(" ")]?.let { return it }
    val sazumi_rest = sazumi_words.drop(1)
    if (sazumi_rest.isEmpty()) return null
    return when (sazumi_words.first()) {
        "geser", "gulir", "scroll", "swipe" -> {
            val sazumi_target = if (sazumi_rest.first() == "ke") sazumi_rest.drop(1) else sazumi_rest
            sazumi_target.singleOrNull()?.let { sazumi_directions[it] }?.let { Command.Scroll(it) }
        }
        "buka", "open" -> {
            val sazumi_name = if (sazumi_rest.size > 1 && sazumi_rest.first() in setOf("aplikasi", "app")) {
                sazumi_rest.drop(1)
            } else {
                sazumi_rest
            }
            Command.Open(sazumi_name.joinToString(" "))
        }
        "tekan", "tap", "press" -> {
            val sazumi_target = if (sazumi_rest.first() in setOf("nomor", "angka", "number")) {
                sazumi_rest.drop(1)
            } else {
                sazumi_rest
            }
            val sazumi_number = parseNumber(sazumi_target)
            if (sazumi_number != null) Command.TapNumber(sazumi_number)
            else Command.ClickText(sazumi_rest.joinToString(" "))
        }
        "klik", "click" -> Command.ClickText(sazumi_rest.joinToString(" "))
        "tulis", "ketik", "type", "write" ->
            Command.Type(sazumi_text.trim().split(sazumi_spaces, limit = 2).getOrElse(1) { "" })
                .takeIf { it.sazumi_text.isNotBlank() }
        else -> null
    }
}

private val sazumi_units = mapOf(
    "nol" to 0, "satu" to 1, "dua" to 2, "tiga" to 3, "empat" to 4,
    "lima" to 5, "enam" to 6, "tujuh" to 7, "delapan" to 8, "sembilan" to 9,
    "zero" to 0, "one" to 1, "two" to 2, "three" to 3, "four" to 4,
    "five" to 5, "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9
)

private val sazumi_teens = mapOf(
    "sepuluh" to 10, "sebelas" to 11,
    "ten" to 10, "eleven" to 11, "twelve" to 12, "thirteen" to 13, "fourteen" to 14, "fifteen" to 15,
    "sixteen" to 16, "seventeen" to 17, "eighteen" to 18, "nineteen" to 19
)

private val sazumi_tens = mapOf(
    "twenty" to 20, "thirty" to 30, "forty" to 40, "fifty" to 50,
    "sixty" to 60, "seventy" to 70, "eighty" to 80, "ninety" to 90
)

private enum class Part { Start, Unit, Teen, Ten, Hundred }

fun parseNumber(sazumi_words: List<String>): Int? {
    if (sazumi_words.isEmpty()) return null
    sazumi_words.singleOrNull()?.toIntOrNull()?.let { return it }
    var sazumi_total = 0
    var sazumi_last = Part.Start
    for (sazumi_word in sazumi_words) {
        val sazumi_open = sazumi_last == Part.Start || sazumi_last == Part.Hundred
        val sazumi_unit = sazumi_units[sazumi_word]
        val sazumi_teen = sazumi_teens[sazumi_word]
        val sazumi_ten = sazumi_tens[sazumi_word]
        val sazumi_after_unit = sazumi_last == Part.Unit && sazumi_total % 10 != 0
        when {
            sazumi_word == "and" && sazumi_last == Part.Hundred -> continue
            sazumi_unit != null && (sazumi_open || sazumi_last == Part.Ten) -> {
                sazumi_total += sazumi_unit
                sazumi_last = Part.Unit
            }
            sazumi_teen != null && sazumi_open -> {
                sazumi_total += sazumi_teen
                sazumi_last = Part.Teen
            }
            sazumi_ten != null && sazumi_open -> {
                sazumi_total += sazumi_ten
                sazumi_last = Part.Ten
            }
            sazumi_word == "seratus" && sazumi_last == Part.Start -> {
                sazumi_total = 100
                sazumi_last = Part.Hundred
            }
            sazumi_word == "belas" && sazumi_after_unit && sazumi_total % 100 < 10 -> {
                sazumi_total += 10
                sazumi_last = Part.Teen
            }
            sazumi_word == "puluh" && sazumi_after_unit && sazumi_total % 100 < 10 -> {
                sazumi_total += sazumi_total % 10 * 9
                sazumi_last = Part.Ten
            }
            (sazumi_word == "ratus" || sazumi_word == "hundred") && sazumi_after_unit && sazumi_total < 10 -> {
                sazumi_total *= 100
                sazumi_last = Part.Hundred
            }
            else -> return null
        }
    }
    return sazumi_total
}

private fun distance(sazumi_first: String, sazumi_second: String): Int {
    var sazumi_row = IntArray(sazumi_second.length + 1) { it }
    for (sazumi_i in 1..sazumi_first.length) {
        val sazumi_next = IntArray(sazumi_second.length + 1)
        sazumi_next[0] = sazumi_i
        for (sazumi_j in 1..sazumi_second.length) {
            val sazumi_cost = if (sazumi_first[sazumi_i - 1] == sazumi_second[sazumi_j - 1]) 0 else 1
            sazumi_next[sazumi_j] = min(
                min(sazumi_row[sazumi_j], sazumi_next[sazumi_j - 1]) + 1,
                sazumi_row[sazumi_j - 1] + sazumi_cost
            )
        }
        sazumi_row = sazumi_next
    }
    return sazumi_row.last()
}

private fun similarity(sazumi_spoken: String, sazumi_label: String): Float {
    val sazumi_first = sazumi_spoken.replace(" ", "")
    val sazumi_second = sazumi_label.replace(" ", "")
    if (sazumi_first.isEmpty() || sazumi_second.isEmpty()) return 0f
    if (sazumi_first == sazumi_second) return 1f
    val sazumi_longest = max(sazumi_first.length, sazumi_second.length)
    val sazumi_ratio = 1f - distance(sazumi_first, sazumi_second).toFloat() / sazumi_longest
    val sazumi_inside = " $sazumi_label ".contains(" $sazumi_spoken ") || " $sazumi_spoken ".contains(" $sazumi_label ")
    if (!sazumi_inside) return sazumi_ratio
    return 0.8f + 0.15f * min(sazumi_first.length, sazumi_second.length) / sazumi_longest
}

fun bestApp(sazumi_name: String, sazumi_labels: List<String>): Int? {
    val sazumi_spoken = cleanText(sazumi_name)
    val sazumi_scores = sazumi_labels.map { similarity(sazumi_spoken, cleanText(it)) }
    val sazumi_best = sazumi_scores.maxOrNull() ?: return null
    return if (sazumi_best >= 0.65f) sazumi_scores.indexOf(sazumi_best) else null
}

fun matchText(sazumi_text: String, sazumi_labels: List<List<String>>): List<Int> {
    val sazumi_spoken = cleanText(sazumi_text)
    if (sazumi_spoken.isEmpty()) return emptyList()
    val sazumi_clean = sazumi_labels.map { sazumi_parts -> sazumi_parts.map { cleanText(it) } }
    val sazumi_exact = sazumi_clean.indices.filter { sazumi_spoken in sazumi_clean[it] }
    if (sazumi_exact.isNotEmpty()) return sazumi_exact
    return sazumi_clean.indices.filter { sazumi_index ->
        sazumi_clean[sazumi_index].any { " $it ".contains(" $sazumi_spoken ") }
    }
}
