package com.sazumi.nekta

import com.sazumi.nekta.voice.Command
import com.sazumi.nekta.voice.Direction
import com.sazumi.nekta.voice.SettingsPage
import com.sazumi.nekta.voice.SystemAction
import com.sazumi.nekta.voice.bestApp
import com.sazumi.nekta.voice.matchText
import com.sazumi.nekta.voice.parseCommand
import com.sazumi.nekta.voice.parseCommands
import com.sazumi.nekta.voice.isQuick
import com.sazumi.nekta.voice.parseNumber
import com.sazumi.nekta.voice.typedText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CommandsTest {
    private val sazumi_apps = listOf("WhatsApp Business", "WhatsApp", "YouTube", "Google Chrome", "Instagram", "Kamera")

    @Test
    fun indonesianCommands() {
        assertEquals(Command.Open("whatsapp"), parseCommand("Buka WhatsApp"))
        assertEquals(Command.Open("kamera"), parseCommand("buka aplikasi kamera"))
        assertEquals(Command.Back, parseCommand("Kembali."))
        assertEquals(Command.Home, parseCommand("BERANDA"))
        assertEquals(Command.Recent, parseCommand("Aplikasi terakhir"))
        assertEquals(Command.Scroll(Direction.Up), parseCommand("Geser ke atas"))
        assertEquals(Command.Scroll(Direction.Down), parseCommand("geser ke bawah!"))
        assertEquals(Command.Scroll(Direction.Left), parseCommand("geser kiri"))
        assertEquals(Command.Scroll(Direction.Right), parseCommand("Geser ke kanan"))
        assertEquals(Command.ShowNumbers, parseCommand("Tampilkan nomor"))
        assertEquals(Command.HideNumbers, parseCommand("Sembunyikan nomor"))
        assertEquals(Command.TapNumber(4), parseCommand("Tekan empat"))
        assertEquals(Command.TapNumber(12), parseCommand("tekan nomor 12"))
        assertEquals(Command.ClickText("rina"), parseCommand("Klik Rina"))
        assertEquals(Command.Type("Halo, apa kabar?"), parseCommand("Tulis Halo, apa kabar?"))
        assertEquals(Command.ClearText, parseCommand("hapus teks"))
        assertEquals(Command.Volume(true), parseCommand("Naikkan suara"))
        assertEquals(Command.Volume(false), parseCommand("Turunkan suara"))
        assertEquals(Command.Stop, parseCommand("Berhenti"))
    }

    @Test
    fun englishCommands() {
        assertEquals(Command.Open("youtube"), parseCommand("Open YouTube"))
        assertEquals(Command.Back, parseCommand("Back"))
        assertEquals(Command.Home, parseCommand("home"))
        assertEquals(Command.Recent, parseCommand("Recent"))
        assertEquals(Command.Scroll(Direction.Up), parseCommand("Scroll up"))
        assertEquals(Command.Scroll(Direction.Down), parseCommand("scroll down"))
        assertEquals(Command.ShowNumbers, parseCommand("Show numbers"))
        assertEquals(Command.HideNumbers, parseCommand("Hide numbers"))
        assertEquals(Command.TapNumber(21), parseCommand("Tap twenty-one"))
        assertEquals(Command.ClickText("send"), parseCommand("Click send"))
        assertEquals(Command.Type("See you at 3"), parseCommand("Type See you at 3"))
        assertEquals(Command.ClearText, parseCommand("Clear text"))
        assertEquals(Command.Volume(true), parseCommand("volume up"))
        assertEquals(Command.Volume(false), parseCommand("Volume down"))
        assertEquals(Command.Stop, parseCommand("stop"))
    }

    @Test
    fun numberCommands() {
        listOf(
            "buka nomor 5", "Buka nomor lima", "tolong tekan nomer 5 dong", "klik lima", "nomor 5", "lima",
            "pilih angka 5", "open number five", "tap 5"
        ).forEach { assertEquals(it, Command.TapNumber(5), parseCommand(it)) }
        assertEquals(Command.HoldNumber(3), parseCommand("tahan nomor tiga"))
        listOf("matikan nomor", "nonaktifkan nomor", "hilangkan nomor ya", "sembunyikan nomer", "turn off numbers")
            .forEach { assertEquals(it, Command.HideNumbers, parseCommand(it)) }
        listOf("tampilin nomor", "aktifkan nomor", "nomor").forEach { assertEquals(it, Command.ShowNumbers, parseCommand(it)) }
    }

    @Test
    fun naturalCommands() {
        assertEquals(Command.Open("whatsapp"), parseCommand("Tolong bukain WhatsApp dong"))
        assertEquals(Command.Back, parseCommand("kembali dong"))
        assertEquals(Command.ClickText("ya"), parseCommand("klik ya"))
        assertEquals(Command.HoldText("rina"), parseCommand("tahan Rina"))
        assertEquals(Command.Scroll(Direction.Down, 3), parseCommand("scroll ke bawah tiga kali"))
        assertEquals(Command.Scroll(Direction.Down), parseCommand("geser layar ke bawah sedikit"))
        assertEquals(Command.Type("Halo, saya mau ya"), parseCommand("tolong ketik Halo, saya mau ya"))
        assertEquals(Command.Search("resep nasi goreng", false), parseCommand("cari resep nasi goreng di Google"))
        assertEquals(Command.Search("lagu anak", true), parseCommand("Cari lagu anak di YouTube"))
        assertEquals(Command.Dial("08123456"), parseCommand("telepon 0812 3456"))
        assertEquals(Command.Torch(true), parseCommand("hidupkan senter"))
        assertEquals(Command.Mute(true), parseCommand("matikan suara"))
        assertEquals(Command.Page(SettingsPage.Wifi), parseCommand("buka Wi-Fi"))
        assertEquals(Command.Page(SettingsPage.Bluetooth), parseCommand("open bluetooth settings"))
        assertEquals(Command.System(SystemAction.Screenshot), parseCommand("ambil screenshot"))
        assertEquals(Command.MovePanel, parseCommand("geser panel"))
        assertEquals(Command.Open("pengaturan"), parseCommand("buka pengaturan"))
    }

    @Test
    fun typedMessages() {
        listOf("ketik pesan halo semua", "Tolong ketikkan pesan teks: halo semua", "type message halo semua", "tulis halo semua")
            .forEach { assertEquals(it, Command.Type("halo semua"), parseCommand(it)) }
        assertEquals(Command.Type("pesan makanan"), parseCommand("ketik kata pesan makanan"))
        assertNull(parseCommand("ketik pesan"))
        assertEquals(listOf(Command.Type("halo lalu pergi"), Command.Send), parseCommands("ketik pesan halo lalu pergi lalu kirim"))
        assertEquals("", typedText("Ketik pesan", null, false))
        assertEquals("", typedText("Nama", "Nama", false))
        assertEquals("", typedText("Nama", null, true))
        assertEquals("halo", typedText("halo", "Ketik pesan", false))
        assertEquals(true, isQuick(parseCommand("kembali")))
        assertEquals(false, isQuick(parseCommand("ketik halo")))
    }

    @Test
    fun joinedCommands() {
        assertEquals(
            listOf(Command.Open("whatsapp"), Command.ShowNumbers),
            parseCommands("Buka WhatsApp lalu tampilkan nomor")
        )
        assertEquals(listOf(Command.Type("makan lalu tidur")), parseCommands("Tulis makan lalu tidur"))
        assertEquals(emptyList<Command>(), parseCommands("cuaca hari ini"))
    }

    @Test
    fun unknownCommands() {
        assertNull(parseCommand(""))
        assertNull(parseCommand("tulis"))
        assertNull(parseCommand("buka"))
        assertNull(parseCommand("geser ke mana"))
        assertNull(parseCommand("cuaca hari ini"))
    }

    @Test
    fun numbersInWords() {
        val sazumi_cases = mapOf(
            "tujuh" to 7, "sepuluh" to 10, "sebelas" to 11, "dua belas" to 12, "dua puluh" to 20,
            "dua puluh satu" to 21, "sembilan puluh sembilan" to 99, "seratus dua belas" to 112,
            "dua ratus tiga puluh" to 230, "nine" to 9, "thirteen" to 13, "forty two" to 42,
            "one hundred and five" to 105, "36" to 36
        )
        sazumi_cases.forEach { (sazumi_text, sazumi_number) ->
            assertEquals(sazumi_text, sazumi_number, parseNumber(sazumi_text.split(" ")))
        }
        listOf("satu dua", "belas", "puluh satu", "rina", "twenty eleven").forEach {
            assertNull(it, parseNumber(it.split(" ")))
        }
    }

    @Test
    fun similarApps() {
        assertEquals(1, bestApp("whatsapp", sazumi_apps))
        assertEquals(1, bestApp("watsap", sazumi_apps))
        assertEquals(0, bestApp("whatsapp business", sazumi_apps))
        assertEquals(2, bestApp("you tube", sazumi_apps))
        assertEquals(2, bestApp("yutub", sazumi_apps))
        assertEquals(3, bestApp("chrome", sazumi_apps))
        assertEquals(1, bestApp("wa", sazumi_apps))
        assertEquals(5, bestApp("camera", sazumi_apps))
        assertNull(bestApp("telegram", sazumi_apps))
        assertNull(bestApp("kalkulator", sazumi_apps))
        assertNull(bestApp("chrome", emptyList()))
    }

    @Test
    fun textMatching() {
        val sazumi_labels = listOf(listOf("Rina", "The photos came out great"), listOf("Send"), listOf("Send later"))
        assertEquals(listOf(0), matchText("rina", sazumi_labels))
        assertEquals(listOf(1), matchText("send", sazumi_labels))
        assertEquals(listOf(0), matchText("photos", sazumi_labels))
        assertEquals(emptyList<Int>(), matchText("rin", sazumi_labels))
        assertEquals(listOf(2), matchText("send latter", sazumi_labels))
        assertEquals(emptyList<Int>(), matchText("do not send", sazumi_labels))
        assertEquals(emptyList<Int>(), matchText("delete", sazumi_labels))
    }
}
