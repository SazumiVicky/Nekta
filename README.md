# Nekta

Use your phone when part of the screen is broken.

Nekta turns the part of the screen that still works into a touchpad. Slide your finger there, a cursor moves over the whole screen, and Nekta presses for you. It also listens to voice commands. It needs no root, account or internet access.

[**Download nekta.apk**](https://github.com/SazumiVicky/Nekta/releases/latest/download/nekta.apk) for Android 7.0 or newer.

| Home | Touchpad | Voice | Numbers |
|---|---|---|---|
| <img src="docs/images/home.png" width="200" alt="Nekta home screen with a map of the broken area"> | <img src="docs/images/touchpad.png" width="200" alt="Touchpad panel and cursor over the Settings app"> | <img src="docs/images/voice.png" width="200" alt="Voice panel with example commands"> | <img src="docs/images/numbers.png" width="200" alt="A number on every button of the Settings app"> |

**For users:** [Install](#install) · [Accessibility permission](#turn-on-the-accessibility-permission) · [Touchpad](#touchpad) · [Voice](#voice-commands) · [Settings](#settings) · [Problems](#problems-and-fixes) · [Privacy](#permissions-and-privacy)

**For developers:** [Build](#build) · [Signing](#signing) · [Project layout](#project-layout) · [How it works](#how-it-works) · [Code rules](#code-rules)

# User guide

## Install

1. Download `nekta.apk` and open it. Allow your browser to install apps if Android asks.
2. Open Nekta and press **Test screen**. Swipe over the whole screen. Squares that stay dark do not feel your finger.
3. Press **Use this map**. Nekta places its touchpad in the part that works.
4. Press **Start Nekta** and turn on the Accessibility permission as shown below.

| 1. Open Nekta | 2. Test the screen | 3. Check the map | 4. Follow the guide |
|---|---|---|---|
| <img src="docs/images/home-new.png" width="200" alt="Home screen before the screen test"> | <img src="docs/images/test.png" width="200" alt="Screen test with a dark broken area at the top right"> | <img src="docs/images/home.png" width="200" alt="Home screen that shows the broken area"> | <img src="docs/images/guide.png" width="200" alt="Guide for the Accessibility permission"> |

If a button sits in the broken part, turn the phone or connect a mouse with an OTG cable.

## Turn on the Accessibility permission

Press **I agree, open Accessibility**, choose **Nekta** and turn it on. On many phones that is all.

Android 13 and newer can block apps that do not come from an app store. Then you see "Restricted setting" or "App was denied access". Do these steps in order:

1. Try to turn on Nekta in Accessibility until the message appears. Close it. This step is needed, because Android shows the option in step 3 only after it has denied access once.
2. Go back to Nekta, confirm that access was denied and press the button that opens **App management**. If you see the app list, choose **Nekta**.
3. Press the three dots in the top corner and choose **Allow restricted settings**. Confirm with your PIN if Android asks.
4. Open Accessibility again, turn on Nekta and press **Allow**. If Android asks for a shortcut, choose **Tap accessibility button** and press **Save**. This button shows and hides the panel.

| Choose Nekta | 1. Wait for this message | 3. Allow it | 4. Turn on Nekta |
|---|---|---|---|
| <img src="docs/images/accessibility.png" width="200" alt="Accessibility settings with Nekta in the list"> | <img src="docs/images/denied.png" width="200" alt="Android message that says Restricted setting"> | <img src="docs/images/app-management.png" width="200" alt="App info menu with Allow restricted settings"> | <img src="docs/images/consent.png" width="200" alt="Android asks to allow full control for Nekta"> |

The names and places of these options differ between phones. If the three dots are missing, open **Settings > Apps > App management > Nekta** yourself.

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
| Back, Home, Recent | The same as the Android buttons |
| Microphone | Open the voice panel |
| Down arrow | Hide the panel. Press and hold it to stop Nekta |
| Android's accessibility button | Show or hide the panel. Opening Nekta also shows it again |

The panel moves to the side when you turn the phone:

<img src="docs/images/landscape.png" width="480" alt="Touchpad on the right side in landscape">

## Voice commands

1. Open **Settings** in Nekta and choose Indonesia or English.
2. Press the microphone on the touchpad, then **Speak**.
3. The first time, allow the microphone. Nekta hides its panel so you can see the question.
4. Say a command.

| Allow the microphone | Say a command | Say a number | Move panel |
|---|---|---|---|
| <img src="docs/images/mic-permission.png" width="200" alt="Android asks to allow Nekta to record audio"> | <img src="docs/images/listening.png" width="200" alt="Voice panel while it listens"> | <img src="docs/images/numbers.png" width="200" alt="Settings app with a number on every button"> | <img src="docs/images/numbers-moved.png" width="200" alt="Number bar after it moved to the top"> |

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

Join commands with "lalu" or "then", for example "Buka WhatsApp lalu tampilkan nomor".

To type the word "pesan" itself, say "Ketik kata pesan". Speech recognition can mishear a word, so check important actions.

### Numbers

Say **Show numbers** to put a number on every button, then say the number you want. If the small bar covers something, say **Move panel**. Say **Hide numbers** or press the crossed number sign to remove them.

## Settings

| Touchpad and cursor | Voice and touch | About |
|---|---|---|
| <img src="docs/images/settings.png" width="200" alt="Settings for the touchpad and cursor"> | <img src="docs/images/settings-more.png" width="200" alt="Settings for voice and touch"> | <img src="docs/images/about.png" width="200" alt="About page with privacy notes"> |

| Setting | What it does |
|---|---|
| Position | Where the panel sits. **Auto** uses the screen map |
| Size | Height of the panel |
| Cursor speed, Cursor size | How fast and how big the cursor is |
| Voice language | Indonesia or English |
| Spoken replies | Reads the answer aloud |
| Vibration | A short buzz when Nekta presses |
| Block ghost touches | Ignores touches in the broken part while Nekta is on |

On the home screen you can turn **Touchpad**, **Voice** and **Floating buttons** on or off.

## Problems and fixes

| Problem | Fix |
|---|---|
| "App was denied access" or "Restricted setting" | Follow [these steps](#turn-on-the-accessibility-permission) |
| No **Allow restricted settings** option | Try to turn on Nekta in Accessibility first, then look again |
| The panel is gone | Press Android's accessibility button or open Nekta |
| The panel covers a button | Push the cursor against the panel, or say **Move panel** |
| Voice does not work | Check the microphone permission and the language in your phone's speech service |
| Text goes nowhere | Press a text field first |
| Android refuses to update Nekta | Remove the old app first. This also removes the screen map and settings |
| Scrolling waits until you lift your finger | This is normal. Android cancels a gesture while a real finger touches the screen |

## Permissions and privacy

- **Accessibility** moves the cursor, presses for you and finds buttons. Nekta reads the screen only when a voice command needs it, and keeps watching only while numbers are shown.
- **Microphone** is on only after you press Speak. Your phone's speech service turns the sound into text and may use the internet under its own privacy policy.

Nekta stores only its settings and the screen map. It has no internet permission, and it does not read or fill password fields. A search command opens Google or YouTube in another app.

## Limits

- It cannot help on the first PIN screen after a restart. Android starts Nekta only after the first unlock.
- Some banking apps refuse to work while an accessibility service is on.
- Constant ghost touches can interrupt a press.
- Dragging after a long press needs Android 8 or newer. Android 7 does a plain swipe.
- TalkBack changes how touch works and can clash with the touchpad.
- Nekta hides its panel only for the voice command **Screenshot**, not for screenshots with the phone's own buttons.

# Developer guide

## Build

GitHub Actions builds the app. Push to `main` or run the **Build** workflow. It:

1. downloads the fonts and creates the static font files
2. runs the unit tests
3. builds and signs the release APK
4. stops if the final manifest has the `INTERNET` permission
5. publishes `nekta.apk` as a GitHub Release

The font files are not in the repository. For a local build, create them first with the commands of the **Download fonts** step in [`build.yml`](.github/workflows/build.yml), then run:

```bash
gradle :app:testDebugUnitTest
gradle :app:assembleRelease
```

| Tool | Version |
|---|---|
| JDK | 17 |
| Gradle | 9.9.4. The repository has no Gradle wrapper |
| Android Gradle Plugin, Kotlin | See [`build.gradle.kts`](build.gradle.kts) |
| Android SDK | compile 37.2, target 37, minimum 24 |

Change `sazumi_version` in [`gradle.properties`](gradle.properties) for a new version name. The version code is the number of the workflow run. Add `[skip ci]` to a commit message when a change needs no new release.

## Signing

Without Secrets, each build uses a temporary debug key and users must remove the old app before they install the next one. To create a permanent key:

1. Make the repository private.
2. Add the Secrets `SAZUMI_KEYSTORE_PASSWORD`, `SAZUMI_KEY_ALIAS` and `SAZUMI_KEY_PASSWORD`. Passwords need at least 6 characters.
3. Run the **Create keystore** workflow once and download its artifact.
4. Save the content of `SAZUMI_KEYSTORE_BASE64.txt` as the Secret `SAZUMI_KEYSTORE_BASE64`.
5. Keep `nekta.jks` and the passwords somewhere safe. Updates are impossible without them.
6. Delete the artifact before you make the repository public again.

## Project layout

All code is Kotlin with Jetpack Compose, in `app/src/main/java/com/sazumi/nekta`.

| Folder | Content |
|---|---|
| `data` | Settings, the screen map, panel placement and the permission guide steps |
| `service` | The accessibility service, overlay windows, touchpad, cursor, number labels, gestures and the screen reader |
| `voice` | Speech recognition, command parsing and command actions |
| `ui` | The app screens, theme and the cat drawings |

Good places to start:

| To change | Open |
|---|---|
| Voice phrases | `voice/Commands.kt` |
| What a command does | `voice/VoiceControl.kt` |
| The touchpad and voice panels | `service/PanelContent.kt` |
| Where the panel may sit | `data/ScreenMap.kt` |
| Taps, swipes and drags | `service/Gestures.kt` |
| The permission guide | `ui/InfoScreens.kt` and `data/GuideStep.kt` |

The unit tests in `app/src/test` cover commands, app and button matching, the screen map and the guide steps.

## How it works

- `NektaService` is an `AccessibilityService`. It draws the panel and cursor as `TYPE_ACCESSIBILITY_OVERLAY` windows, so Nekta needs no overlay permission.
- Taps and swipes use `dispatchGesture`. A real touch cancels such a gesture, so scrolls and drags run after the finger lifts.
- The screen map is a grid stored for the upright phone and rotated when the display turns.
- Voice commands go through `SpeechRecognizer`. It uses recognition on the device when available, otherwise the phone's speech service. `Commands.kt` turns the text into a `Command`, and `VoiceControl.kt` picks the result that fits the apps and buttons on the phone.
- Text goes into a field through the accessibility input connection on Android 13 and newer, and through `ACTION_SET_TEXT` on older versions.
- Android can hide the state of its restricted settings from the app. The guide then asks the user whether access was denied.

## Code rules

- Own variables, parameters and properties start with `sazumi_`.
- No comments in the code.
- Do not add the `INTERNET` permission. The build fails if it appears.
- Do not log or store screen content, speech or typed text.
- Add or update a test in `CommandsTest.kt` when you change a voice command.

Fonts: [Bricolage Grotesque](https://github.com/google/fonts/tree/main/ofl/bricolagegrotesque) and [Instrument Sans](https://github.com/google/fonts/tree/main/ofl/instrumentsans), SIL Open Font License.
