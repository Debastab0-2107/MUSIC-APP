<p align="center">
  <img src="https://readme-typing-svg.demolab.com?font=Space+Grotesk&weight=700&size=28&duration=2600&pause=900&color=F5F5F5&center=true&vCenter=true&width=720&lines=MyMusic+Help+%26+Setup+Guide;Run+it+locally+in+minutes;Troubleshoot+common+issues" alt="Help banner" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Need_help%3F-You're_covered-2ea44f?style=for-the-badge" alt="help" />
  <img src="https://img.shields.io/badge/Platform-Android_14%2B_(API_34%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="platform" />
</p>

# 🆘 HELP.md — MyMusic

Welcome! This guide helps you run, use, and troubleshoot **MyMusic** locally.

> **Project credit:** Idea & interface by **Debastab Das**. Engineering/automation assistance by **Claude Code (OpenCode)**.

---

## 📋 What you need

- **Android Studio** (latest stable recommended)
- **JDK 17** (AGP/Gradle compatible; Android Studio bundled JBR works fine)
- An Android device or emulator running **Android 14+ (API 34+)** (`minSdk = 34`)
- Some local audio files on the device (`.mp3`, `.m4a`, etc.)

---

## 🚀 Quick start

1. **Clone the repo**
   ```bash
   git clone https://github.com/Debastab0-2107/MUSIC-APP.git
   cd MUSIC-APP
   ```
2. **Open in Android Studio** (`File > Open` → project folder). Let Gradle sync.
3. **Local SDK path (automatic for most):** Android Studio creates `local.properties` with your SDK path. This file is **gitignored** (machine-specific) — do **not** commit it.
4. **Run on a device/emulator** (API 34+). On first launch grant:
   - **Music and audio** (`READ_MEDIA_AUDIO`) — required to list/play your songs.
   - **Notifications** (`POST_NOTIFICATIONS`, Android 13+) — required to show the media playback notification/lock-screen controls. If denied, playback still works in-app.
5. **Build from terminal (optional):**
   ```powershell
   .\gradlew.bat assembleDebug
   ```

---

## 🎮 How to use the app

- **Library** — browse Songs / Albums / Artists / Favorites / Recently Played / Playlists. Tap a song to play.
- **Sort** — use the **Sort** chip (Date added newest/oldest, A–Z, Z–A). Your choice is saved.
- **Search** — open the Search tab, type title/artist/album; tap a result to play.
- **Mini player** — appears when a track is loaded; tap it to open Now Playing, or use Play/Pause.
- **Now Playing** — switch **Cassette / CD** face above the artwork (saved). Use seek bar, prev/play/next, shuffle, repeat, favorite, and the **Queue** sheet.
- **Recently Played** — automatically records tracks you start playing (deduped, newest first, **max 150**).
- **Playlists** — Playlists tab → **New** to create. Use the **+** on a song row to add it to a playlist. Open a playlist to play its songs; delete with the trash icon.

---

## 🧩 Common issues & fixes

### 1) `SDK location not found`
- Open the project in Android Studio and let it generate `local.properties`, **or** create `local.properties` with:
  ```properties
  sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk
  ```
  (Use your actual SDK path. Keep this file local — it is gitignored.)

### 2) No songs show up
- Confirm you granted **Music and audio** permission.
- Make sure the device actually has local audio files.
- Pull down / reopen the app after granting permission (the app refreshes on grant).

### 3) No notification / lock-screen controls
- Grant **Notifications** permission (Android 13+).
- Start playing a track (the media notification appears for an active media session).
- Check that system notification categories for the app are enabled.

### 4) Build fails with JDK/Gradle errors
- Use **JDK 17**. In Android Studio: *Settings → Build Tools → Gradle → Gradle JDK*.
- Then run: `.\gradlew.bat --stop` and build again.

### 5) I see a black screen after permission
- This was addressed by loading the library on permission grant and wiring a single UI state. If it happens on a device, grab `adb logcat` around launch and open an issue with the stack trace + device/Android version.

---

## 🔐 Files you should NOT commit (already gitignored)

- `local.properties` (machine SDK path)
- `*.jks` / `*.keystore` / `keystore.properties` / signing files
- `.env` / secrets
- `/build/`, `.gradle/`, `.idea/` workspace files, `.kotlin/`, captures
- `google-services.json` / `GoogleService-Info.plist` (if ever added)

> If you accidentally committed a secret/keystore, **rotate it** and remove it from history — deleting the file alone is not enough.

---

## 🗺️ Where things live (for contributors)

| Area | File(s) |
|---|---|
| Media notification / session | `app/src/main/java/com/example/mymusic/player/PlaybackService.kt` |
| Playback/queue/seek | `app/src/main/java/com/example/mymusic/ui/PlaybackController.kt` |
| UI state & persistence | `app/src/main/java/com/example/mymusic/ui/ViewModel.kt` |
| Fallback artwork | `app/src/main/java/com/example/mymusic/ui/ArtworkResolver.kt` + `res/drawable-nodpi/fallback_art_*` |
| Screens | `app/src/main/java/com/example/mymusic/ui/screens/` |
| Permissions/service manifest | `app/src/main/AndroidManifest.xml` |

---

## 💬 Need more help?

- Open an issue: https://github.com/Debastab0-2107/MUSIC-APP/issues
- Include: device model, Android version, steps to reproduce, and (if crash) a logcat snippet.

<p align="center">
  <img src="https://capsule-render.vercel.app/api?type=waving&color=0:0b0c0e,40:1a1d22,100:0b0c0e&height=100&section=footer&text=&fontSize=0&animation=twinkling" alt="footer wave" />
</p>
