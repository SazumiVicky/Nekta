package com.sazumi.nekta.voice

import java.util.Locale
import kotlin.math.max
import kotlin.math.min

enum class Direction { Up, Down, Left, Right }

enum class SystemAction { Notifications, QuickSettings, Lock, Screenshot, Power, Split }

enum class MediaAction { Toggle, Next, Previous }

enum class SettingsPage { Wifi, Bluetooth, Location, Battery, Display, Sound }

sealed class Command {
    data class Open(val sazumi_name: String) : Command()
    data class Scroll(val sazumi_direction: Direction, val sazumi_times: Int = 1) : Command()
    data class TapNumber(val sazumi_number: Int) : Command()
    data class HoldNumber(val sazumi_number: Int) : Command()
    data class ClickText(val sazumi_text: String) : Command()
    data class HoldText(val sazumi_text: String) : Command()
    data class Type(val sazumi_text: String) : Command()
    data class Search(val sazumi_text: String, val sazumi_video: Boolean) : Command()
    data class Dial(val sazumi_number: String) : Command()
    data class Volume(val sazumi_up: Boolean) : Command()
    data class Mute(val sazumi_on: Boolean) : Command()
    data class Torch(val sazumi_on: Boolean) : Command()
    data class Media(val sazumi_action: MediaAction) : Command()
    data class System(val sazumi_action: SystemAction) : Command()
    data class Page(val sazumi_page: SettingsPage) : Command()
    data object Back : Command()
    data object Home : Command()
    data object Recent : Command()
    data object ShowNumbers : Command()
    data object HideNumbers : Command()
    data object MovePanel : Command()
    data object Touchpad : Command()
    data object ClearText : Command()
    data object Paste : Command()
    data object Enter : Command()
    data object Send : Command()
    data object Time : Command()
    data object Help : Command()
    data object Stop : Command()
}

private val sazumi_symbols = Regex("[^\\p{L}\\p{N}]+")
private val sazumi_spaces = Regex("\\s+")
private val sazumi_joiners = Regex("\\s+(?:lalu|kemudian|terus|setelah itu|and then|then)\\s+", RegexOption.IGNORE_CASE)

private val sazumi_phrases: Map<String, Command> = buildMap {
    fun add(sazumi_command: Command, vararg sazumi_texts: String) = sazumi_texts.forEach { put(it, sazumi_command) }

    mapOf(
        SettingsPage.Wifi to listOf("wifi", "wi fi"),
        SettingsPage.Bluetooth to listOf("bluetooth", "blutut"),
        SettingsPage.Location to listOf("lokasi", "gps", "location"),
        SettingsPage.Battery to listOf("baterai", "battery"),
        SettingsPage.Display to listOf("layar", "tampilan", "display"),
        SettingsPage.Sound to listOf("suara", "sound")
    ).forEach { (sazumi_page, sazumi_names) ->
        sazumi_names.forEach { sazumi_name ->
            val sazumi_command = Command.Page(sazumi_page)
            listOf("buka pengaturan", "pengaturan", "buka setelan", "setelan")
                .forEach { put("$it $sazumi_name", sazumi_command) }
            listOf("buka $sazumi_name settings", "$sazumi_name settings").forEach { put(it, sazumi_command) }
            if (sazumi_page != SettingsPage.Display && sazumi_page != SettingsPage.Sound) {
                listOf("buka", "nyalakan", "matikan", "turn on", "turn off")
                    .forEach { put("$it $sazumi_name", sazumi_command) }
            }
        }
    }
    add(Command.Back, "kembali", "mundur", "back", "go back")
    add(
        Command.Home, "beranda", "ke beranda", "kembali ke beranda", "buka beranda", "layar utama", "ke layar utama",
        "tutup aplikasi", "home", "go home", "home screen", "close app"
    )
    add(
        Command.Recent, "aplikasi terakhir", "aplikasi terbaru", "buka aplikasi terakhir", "buka aplikasi terbaru",
        "recent", "recents", "recent apps", "buka recent apps"
    )
    listOf("nomor", "angka", "nomornya", "numbers", "number").forEach { sazumi_name ->
        listOf("tampilkan", "nyalakan", "show", "show the", "turn on").forEach { put("$it $sazumi_name", Command.ShowNumbers) }
        listOf("sembunyikan", "matikan", "hapus", "tutup", "hide", "hide the", "turn off", "remove")
            .forEach { put("$it $sazumi_name", Command.HideNumbers) }
        put(sazumi_name, Command.ShowNumbers)
    }
    add(Command.MovePanel, "pindahkan panel", "pindah panel", "geser panel", "move panel", "move the panel")
    add(Command.Touchpad, "touchpad", "buka touchpad", "tampilkan touchpad", "show touchpad")
    add(Command.ClearText, "hapus teks", "hapus tulisan", "hapus semua teks", "kosongkan teks", "clear text", "delete text")
    add(Command.Paste, "tempel", "tempelkan", "paste")
    add(Command.Send, "kirim", "kirimkan", "kirim pesan", "send", "send it", "send message")
    add(Command.Enter, "enter", "tekan enter", "press enter")
    add(
        Command.Volume(true), "naikkan suara", "besarkan suara", "keraskan suara", "naikkan volume", "besarkan volume",
        "volume naik", "volume up", "turn up volume", "turn up the volume", "louder"
    )
    add(
        Command.Volume(false), "turunkan suara", "kecilkan suara", "pelankan suara", "turunkan volume", "kecilkan volume",
        "volume turun", "volume down", "turn down volume", "turn down the volume", "quieter"
    )
    add(Command.Mute(true), "matikan suara", "bisukan", "bisukan suara", "senyapkan", "mute")
    add(Command.Mute(false), "nyalakan suara", "bunyikan suara", "unmute")
    add(
        Command.Torch(true), "senter", "nyalakan senter", "nyalakan lampu senter", "buka senter", "flashlight",
        "flashlight on", "turn on flashlight", "turn on the flashlight"
    )
    add(
        Command.Torch(false), "matikan senter", "matikan lampu senter", "tutup senter", "flashlight off",
        "turn off flashlight", "turn off the flashlight"
    )
    add(
        Command.Media(MediaAction.Toggle), "putar", "putar musik", "putar lagu", "lanjutkan musik", "jeda", "jeda musik",
        "hentikan musik", "play", "pause", "play music", "pause music"
    )
    add(
        Command.Media(MediaAction.Next), "lagu berikutnya", "lagu selanjutnya", "musik berikutnya",
        "next song", "next track"
    )
    add(Command.Media(MediaAction.Previous), "lagu sebelumnya", "musik sebelumnya", "previous song", "previous track")
    add(
        Command.System(SystemAction.Notifications), "notifikasi", "buka notifikasi", "tampilkan notifikasi",
        "lihat notifikasi", "notifications", "buka notifications", "show notifications"
    )
    add(
        Command.System(SystemAction.QuickSettings), "pengaturan cepat", "buka pengaturan cepat", "panel kontrol",
        "quick settings", "buka quick settings"
    )
    add(
        Command.System(SystemAction.Lock), "kunci layar", "kunci hp", "matikan layar", "lock", "lock screen",
        "lock the screen", "lock phone"
    )
    add(
        Command.System(SystemAction.Screenshot), "tangkapan layar", "ambil tangkapan layar", "ambil screenshot",
        "tangkap layar", "screenshot", "screen shot", "take screenshot", "take a screenshot"
    )
    add(Command.System(SystemAction.Power), "menu daya", "buka menu daya", "power menu", "buka power menu")
    add(Command.System(SystemAction.Split), "layar terpisah", "bagi layar", "split screen")
    add(Command.Scroll(Direction.Down), "turun", "bawah", "ke bawah", "down", "page down")
    add(Command.Scroll(Direction.Up), "naik", "atas", "ke atas", "up", "page up")
    add(Command.Time, "jam berapa", "jam berapa ini", "pukul berapa", "what time is it", "what is the time")
    add(
        Command.Help, "bantuan", "bisa apa", "kamu bisa apa", "bisa apa saja", "daftar perintah", "help",
        "what can i say", "what can you do"
    )
    add(Command.Stop, "berhenti", "stop", "stop nekta", "tutup nekta", "matikan nekta", "turn off nekta")
}

private val sazumi_directions = mapOf(
    "atas" to Direction.Up, "naik" to Direction.Up, "up" to Direction.Up,
    "bawah" to Direction.Down, "turun" to Direction.Down, "down" to Direction.Down,
    "kiri" to Direction.Left, "left" to Direction.Left,
    "kanan" to Direction.Right, "right" to Direction.Right
)

private val sazumi_aliases: Map<String, String> = buildMap {
    mapOf(
        "tampilkan" to "tampilin tampilan munculkan munculin tunjukkan tunjukin perlihatkan",
        "sembunyikan" to "sembunyiin hilangkan hilangin",
        "matikan" to "matiin nonaktifkan nonaktifin disable",
        "nyalakan" to "nyalain hidupkan hidupin aktifkan aktifin enable",
        "buka" to "bukain bukakan jalankan open launch",
        "tekan" to "pencet pilih ketuk sentuh tap press select choose",
        "klik" to "klick click",
        "tahan" to "hold",
        "geser" to "geserkan gulir gulirkan skrol scroll swipe usap",
        "tulis" to "tuliskan ketik ketikkan ketikan type write",
        "cari" to "carikan cariin search googling",
        "telepon" to "telpon telfon hubungi call dial",
        "naikkan" to "naikan naikin",
        "turunkan" to "turunin",
        "besarkan" to "besarin gedein",
        "kecilkan" to "kecilin",
        "kembali" to "balik"
    ).forEach { (sazumi_word, sazumi_others) -> sazumi_others.split(" ").forEach { put(it, sazumi_word) } }
}

private val sazumi_starts = setOf(
    "tolong", "coba", "mohon", "silakan", "nekta", "hei", "hey", "hai", "oke", "ok", "saya", "aku", "mau", "ingin",
    "bisa", "please", "can", "could", "you", "i", "want", "to"
)
private val sazumi_ends = setOf("dong", "ya", "yah", "deh", "sih", "sekarang", "saja", "aja", "please", "now")
private val sazumi_text_names = setOf("pesan", "teks", "tulisan", "kalimat", "message", "text")
private val sazumi_field_hints = setOf(
    "ketik pesan", "tulis pesan", "kirim pesan", "pesan", "pesan teks", "ketik di sini", "tulis komentar",
    "tambahkan komentar", "cari", "telusuri", "type a message", "type message", "message", "text message",
    "send message", "write a message", "add a comment", "search"
)
private val sazumi_verbs = setOf("buka", "tekan", "klik", "tahan", "cari", "telepon", "tulis")
private val sazumi_number_words = setOf("nomor", "nomer", "angka", "number")
private val sazumi_scroll_extras = setOf("ke", "layar", "halaman", "sedikit", "dikit", "lagi", "to", "the", "page", "screen")

fun cleanText(sazumi_text: String): String =
    sazumi_text.lowercase(Locale.ROOT).replace(sazumi_symbols, " ").trim()

private fun words(sazumi_text: String) = cleanText(sazumi_text).split(" ").filter { it.isNotEmpty() }

private fun phrase(sazumi_words: List<String>): Command? {
    if (sazumi_words.isEmpty()) return null
    val sazumi_plain = sazumi_words.map { if (it == "nomer") "nomor" else it }
    sazumi_phrases[sazumi_plain.joinToString(" ")]?.let { return it }
    val sazumi_first = sazumi_aliases[sazumi_plain.first()] ?: return null
    return sazumi_phrases[(listOf(sazumi_first) + sazumi_plain.drop(1)).joinToString(" ")]
}

fun typedText(sazumi_text: String?, sazumi_hint: String?, sazumi_hint_shown: Boolean): String = when {
    sazumi_text == null || sazumi_hint_shown || sazumi_text == sazumi_hint -> ""
    cleanText(sazumi_text) in sazumi_field_hints -> ""
    else -> sazumi_text
}

fun isQuick(sazumi_command: Command?) = when (sazumi_command) {
    null, is Command.Open, is Command.Type, is Command.Search, is Command.Dial,
    is Command.ClickText, is Command.HoldText -> false
    else -> true
}

fun parseCommands(sazumi_text: String): List<Command> {
    val sazumi_parts = sazumi_text.trim().split(sazumi_joiners)
    if (sazumi_parts.size > 1 && parseCommand(sazumi_parts.first()) !is Command.Type) {
        val sazumi_all = sazumi_parts.mapNotNull { parseCommand(it) }
        if (sazumi_all.size == sazumi_parts.size) return sazumi_all
    }
    if (sazumi_parts.size > 1) {
        val sazumi_last = parseCommand(sazumi_parts.last())
        val sazumi_start = sazumi_joiners.findAll(sazumi_text.trim()).last().range.first
        val sazumi_typed = parseCommand(sazumi_text.trim().substring(0, sazumi_start))
        if (sazumi_typed is Command.Type && (sazumi_last == Command.Send || sazumi_last == Command.Enter)) {
            return listOfNotNull(sazumi_typed, sazumi_last)
        }
    }
    return listOfNotNull(parseCommand(sazumi_text))
}

fun parseCommand(sazumi_text: String): Command? {
    val sazumi_said = words(sazumi_text)
    phrase(sazumi_said)?.let { return it }
    var sazumi_words = sazumi_said.dropWhile { it in sazumi_starts }
    if (sazumi_words.isEmpty()) return null
    phrase(sazumi_words)?.let { return it }
    val sazumi_verb = sazumi_words.first().let { sazumi_aliases[it] ?: it }
    if (sazumi_verb == "tulis") {
        val sazumi_typed = sazumi_text.trim().split(sazumi_spaces)
            .dropWhile { cleanText(it).let { sazumi_word -> sazumi_word.isEmpty() || sazumi_word in sazumi_starts } }
            .drop(1)
            .dropWhile { cleanText(it).let { sazumi_word -> sazumi_word.isEmpty() || sazumi_word in sazumi_text_names } }
            .let { if (cleanText(it.firstOrNull().orEmpty()) in setOf("kata", "word") && it.size > 1) it.drop(1) else it }
            .joinToString(" ")
        return if (sazumi_typed.isBlank()) null else Command.Type(sazumi_typed)
    }
    val sazumi_least = if (sazumi_verb in sazumi_verbs) 2 else 1
    while (sazumi_words.size > sazumi_least && sazumi_words.last() in sazumi_ends) sazumi_words = sazumi_words.dropLast(1)
    phrase(sazumi_words)?.let { return it }
    parseNumber(sazumi_words)?.let { return Command.TapNumber(it) }
    val sazumi_rest = sazumi_words.drop(1)
    if (sazumi_rest.isEmpty()) return null
    val sazumi_named = sazumi_rest.first() in sazumi_number_words
    val sazumi_number = parseNumber(if (sazumi_named) sazumi_rest.drop(1) else sazumi_rest)
    val sazumi_target = sazumi_rest.joinToString(" ")
    return when (sazumi_verb) {
        in sazumi_number_words -> parseNumber(sazumi_rest)?.let { Command.TapNumber(it) }
        "geser" -> parseScroll(sazumi_rest)
        "buka" -> when {
            sazumi_number != null -> Command.TapNumber(sazumi_number)
            sazumi_rest.size > 1 && sazumi_rest.first() in setOf("aplikasi", "app", "the") ->
                Command.Open(sazumi_rest.drop(1).joinToString(" "))
            else -> Command.Open(sazumi_target)
        }
        "tekan", "klik" ->
            if (sazumi_number != null) Command.TapNumber(sazumi_number) else Command.ClickText(sazumi_target)
        "tahan" ->
            if (sazumi_number != null) Command.HoldNumber(sazumi_number) else Command.HoldText(sazumi_target)
        "cari" -> parseSearch(sazumi_rest)
        "telepon" -> sazumi_rest.joinToString("") { sazumi_units[it]?.toString() ?: it }
            .takeIf { it.length >= 3 && it.all(Char::isDigit) }
            ?.let { Command.Dial(it) }
        else -> null
    }
}

private fun parseScroll(sazumi_rest: List<String>): Command? {
    var sazumi_words = sazumi_rest
    var sazumi_times = 1
    if (sazumi_words.size > 2 && sazumi_words.last() in setOf("kali", "times")) {
        sazumi_times = parseNumber(listOf(sazumi_words[sazumi_words.size - 2])) ?: return null
        sazumi_words = sazumi_words.dropLast(2)
    }
    val sazumi_direction = sazumi_words.filterNot { it in sazumi_scroll_extras }.singleOrNull() ?: return null
    return sazumi_directions[sazumi_direction]?.let { Command.Scroll(it, sazumi_times.coerceIn(1, 10)) }
}

private fun parseSearch(sazumi_rest: List<String>): Command? {
    var sazumi_words = if (sazumi_rest.first() == "for") sazumi_rest.drop(1) else sazumi_rest
    var sazumi_video = false
    val sazumi_place = sazumi_words.takeLast(2)
    if (sazumi_place.size == 2 && sazumi_place.first() in setOf("di", "on", "in")) {
        sazumi_video = sazumi_place.last() == "youtube"
        if (sazumi_video || sazumi_place.last() in setOf("google", "internet")) sazumi_words = sazumi_words.dropLast(2)
    }
    return if (sazumi_words.isEmpty()) null else Command.Search(sazumi_words.joinToString(" "), sazumi_video)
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

private fun likeness(sazumi_first: String, sazumi_second: String): Float {
    val sazumi_longest = max(sazumi_first.length, sazumi_second.length)
    return if (sazumi_longest == 0) 0f else 1f - distance(sazumi_first, sazumi_second).toFloat() / sazumi_longest
}

private fun similarity(sazumi_spoken: String, sazumi_label: String): Float {
    val sazumi_first = sazumi_spoken.replace(" ", "")
    val sazumi_second = sazumi_label.replace(" ", "")
    if (sazumi_first.isEmpty() || sazumi_second.isEmpty()) return 0f
    if (sazumi_first == sazumi_second) return 1f
    val sazumi_longest = max(sazumi_first.length, sazumi_second.length)
    val sazumi_ratio = likeness(sazumi_first, sazumi_second)
    val sazumi_inside = " $sazumi_label ".contains(" $sazumi_spoken ") || " $sazumi_spoken ".contains(" $sazumi_label ")
    if (!sazumi_inside) return sazumi_ratio
    return 0.8f + 0.15f * min(sazumi_first.length, sazumi_second.length) / sazumi_longest
}

private val sazumi_app_names = mapOf(
    "wa" to "whatsapp", "ig" to "instagram", "yt" to "youtube", "fb" to "facebook",
    "kamera" to "camera", "galeri" to "gallery", "foto" to "photos", "pengaturan" to "settings", "setelan" to "settings",
    "telepon" to "phone", "pesan" to "messages", "kontak" to "contacts", "kalkulator" to "calculator",
    "jam" to "clock", "kalender" to "calendar", "peta" to "maps", "toko play" to "play store"
)

fun bestApp(sazumi_name: String, sazumi_labels: List<String>, sazumi_least: Float = 0.65f): Int? {
    val sazumi_spoken = cleanText(sazumi_name)
    val sazumi_names = listOf(sazumi_spoken) +
        sazumi_app_names.filter { it.key == sazumi_spoken || it.value == sazumi_spoken }
            .map { if (it.key == sazumi_spoken) it.value else it.key }
    val sazumi_scores = sazumi_labels.map { sazumi_label ->
        sazumi_names.maxOf { similarity(it, cleanText(sazumi_label)) }
    }
    val sazumi_best = sazumi_scores.maxOrNull() ?: return null
    return if (sazumi_best >= sazumi_least) sazumi_scores.indexOf(sazumi_best) else null
}

fun matchText(sazumi_text: String, sazumi_labels: List<List<String>>): List<Int> {
    val sazumi_spoken = cleanText(sazumi_text)
    if (sazumi_spoken.isEmpty()) return emptyList()
    val sazumi_clean = sazumi_labels.map { sazumi_parts -> sazumi_parts.map { cleanText(it) } }
    val sazumi_exact = sazumi_clean.indices.filter { sazumi_spoken in sazumi_clean[it] }
    if (sazumi_exact.isNotEmpty()) return sazumi_exact
    val sazumi_inside = sazumi_clean.indices.filter { sazumi_index ->
        sazumi_clean[sazumi_index].any { " $it ".contains(" $sazumi_spoken ") }
    }
    if (sazumi_inside.isNotEmpty()) return sazumi_inside
    val sazumi_scores = sazumi_clean.map { sazumi_parts -> sazumi_parts.maxOfOrNull { likeness(sazumi_spoken, it) } ?: 0f }
    val sazumi_best = sazumi_scores.maxOrNull() ?: return emptyList()
    return if (sazumi_best >= 0.78f) sazumi_scores.indices.filter { sazumi_scores[it] == sazumi_best } else emptyList()
}
