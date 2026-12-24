# Nekta

Use your phone when part of the screen is broken.

Nekta turns the part of the screen that still works into a touchpad. Slide your finger there, a cursor moves over the whole screen, and Nekta presses for you. It also listens to voice commands. It needs no root, account or internet access.

[**Download nekta.apk**](https://github.com/SazumiVicky/Nekta/releases/latest/download/nekta.apk)

Android 7.0 or newer.

## Install

1. Download `nekta.apk` and open it. Allow your browser to install apps if Android asks.
2. Open Nekta, press **Test screen** and swipe everywhere. Squares that stay dark are broken.
3. Press **Use this map**, then **Start Nekta**.
4. Follow the guide to turn on the Accessibility permission.

Android 13 and newer can block this permission for apps from outside the Play Store with the message "App was denied access" or "Restricted setting". Nekta shows which step is next: try to turn it on once so Android shows the message, press the button to open Nekta in **App management**, press the three dots (or scroll to the bottom), choose **Allow restricted settings** and turn on Nekta again. The option appears only after the first try. If it is missing, go back to the app list and choose Nekta there.

If a button sits in the broken part, turn the phone or connect a mouse with an OTG cable.

## Touchpad

| Action | Result |
|---|---|
| Slide | Move the cursor |
| Quick tap or **Tap** | Press at the cursor |
| **Hold** | Long press. Then slide and tap the pad to drag, or press **Tap** for a normal press |
| Slide on the right bar | Scroll up or down when you lift your finger |
| Slide on the bottom bar | Scroll left or right when you lift your finger |
| Tap an arrow on a bar | Scroll one step that way |
| Two fingers | Scroll in any direction |
| Push the cursor against the panel | Move the panel to another working part |
| Down arrow | Hide the panel. Press and hold it to stop Nekta |
| Android's accessibility button | Show or hide the panel. Opening Nekta also shows it again |

## Voice commands

Press **Speak** first. Choose the language in Settings.

| Indonesia | English |
|---|---|
| Buka WhatsApp | Open WhatsApp |
| Kembali, Beranda, Aplikasi terakhir | Back, Home, Recent |
| Geser ke atas, bawah, kiri, kanan | Scroll up, down, left, right |
| Geser ke bawah 3 kali | Scroll down 3 times |
| Tampilkan nomor, Sembunyikan nomor | Show numbers, Hide numbers |
| Tekan empat, Buka nomor 4 | Tap four, Open number 4 |
| Klik Rina | Click Rina |
| Tahan nomor 4, Tahan Rina | Hold number 4, Hold Rina |
| Pindahkan panel, Touchpad | Move panel, Touchpad |
| Tulis halo, Ketik pesan halo | Type hello, Type message hello |
| Ketik halo lalu kirim | Type hello then send |
| Hapus teks, Tempel, Enter, Kirim | Clear text, Paste, Enter, Send |
| Cari resep nasi goreng, Cari lagu di YouTube | Search fried rice recipe, Search songs on YouTube |
| Telepon 0812 3456 | Call 0812 3456 |
| Naikkan suara, Turunkan suara, Matikan suara | Volume up, Volume down, Mute |
| Putar musik, Jeda, Lagu berikutnya | Play, Pause, Next song |
| Nyalakan senter, Matikan senter | Flashlight on, Flashlight off |
| Notifikasi, Pengaturan cepat, Tangkapan layar | Notifications, Quick settings, Screenshot |
| Kunci layar, Menu daya, Bagi layar | Lock screen, Power menu, Split screen |
| Buka wifi, Pengaturan bluetooth | Open wifi, Bluetooth settings |
| Jam berapa, Bantuan | What time is it, Help |
| Berhenti | Stop |

Join commands with "lalu" or "then", for example "Buka WhatsApp lalu tampilkan nomor". To type the word "pesan" itself, say "Ketik kata pesan". Speech recognition can mishear a word, so check important actions.

## Permissions

- **Accessibility** moves the cursor, presses for you and finds buttons. Nekta reads the screen only when a voice command needs it, and keeps watching only while numbers are shown.
- **Microphone** is on only after you press Speak. Your phone's speech service turns the sound into text and may use the internet under its own privacy policy.

Nekta stores only its settings and the screen map. It has no internet permission, and it does not read or fill password fields.

## Limits

- It cannot help on the first PIN screen after a restart. Android starts Nekta only after the first unlock.
- Some banking apps refuse to work while an accessibility service is on.
- Android cancels a gesture when a real touch arrives, so scrolling and dragging run after you lift your finger. Constant ghost touches can interrupt a press.
- Dragging after a long press needs Android 8 or newer. Android 7 does a plain swipe.
- TalkBack changes how touch works and can clash with the touchpad.

## Build

Push to `main` or run the **Build** workflow. It downloads the fonts, runs the tests and publishes `nekta.apk` as a release.

To sign updates with the same key, keep the repository private and add the Secrets `SAZUMI_KEYSTORE_PASSWORD`, `SAZUMI_KEY_ALIAS` and `SAZUMI_KEY_PASSWORD`. Run **Create keystore** once, download the artifact and save the content of `SAZUMI_KEYSTORE_BASE64.txt` as the Secret `SAZUMI_KEYSTORE_BASE64`. Keep a copy of the key somewhere safe. After that the repository can be public.

Fonts: [Bricolage Grotesque](https://github.com/google/fonts/tree/main/ofl/bricolagegrotesque) and [Instrument Sans](https://github.com/google/fonts/tree/main/ofl/instrumentsans), SIL Open Font License.
