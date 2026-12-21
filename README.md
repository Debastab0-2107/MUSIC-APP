<p align="center">
  <img src="https://readme-typing-svg.demolab.com?font=Space+Grotesk&weight=700&size=32&duration=2600&pause=900&color=F5F5F5&center=true&vCenter=true&width=860&lines=MyMusic+%E2%80%94+Android+Music+Player;Designed+%26+imagined+by+Debastab+Das;Built+with+Jetpack+Compose+%2B+Media3;Cassette+%2B+CD+faces+%E2%80%A2+Real+notifications+%E2%80%A2+Local+library" alt="MyMusic animated banner" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Playback-Media3%20%2B%20MediaSession-111111?style=for-the-badge&logo=android&logoColor=white" alt="Media3" />
  <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Min%20SDK-34-111111?style=for-the-badge" alt="Min SDK 34" />
</p>

<p align="center">
  <i>A clean, dark, local-music player with a tactile Now Playing experience — cassette &amp; CD.</i><br/>
  <sub><b>Idea &amp; interface developed by <a href="https://github.com/Debastab0-2107">Debastab Das</a>.</b> Engineering/automation support: Claude Code (OpenCode).</sub>
</p>

<p align="center">
  <img src="https://capsule-render.vercel.app/api?type=waving&color=0:0b0c0e,40:1a1d22,100:0b0c0e&height=140&section=header&text=&fontSize=0&animation=twinkling" alt="wave" />
</p>

---

## 🎶 What is MyMusic?

**MyMusic** is an offline Android music player that scans audio from your device and plays it with a rich, physical-feeling Now Playing screen. It ships two switchable faces — a **cassette/recorder** and a **CD/turntable** — while keeping the real work (queue, seek, background playback, notification controls) solid and reliable.

> 🧠 **Credits / authorship**
> - **Concept, product idea & UI/interface direction:** [Debastab Das](https://github.com/Debastab0-2107)
> - **Implementation & automation assistance:** Claude Code (OpenCode agent) — used to wire features, refactors, and build fixes under the above direction.

---

## ✨ Features

|  | Feature | Details |
|---:|---|---|
| 🎛️ | **Two Now Playing faces** | **Cassette / Recorder** (default) and **CD / Turntable**. Switch above the face; choice is **persisted** across tracks & restarts. Faces are mutually exclusive (no overlay). |
| 📼 | **Cassette face** | Album art stays **static**. Only the two reel orbiting dots animate while playing and pause in place. Metallic shell preserved; no stray outer border/screws. |
| 💿 | **CD face** | Album art sits in a rotating disc with a center spindle. Disc rotates only while playing and pauses in place. Tonearm swings **onto** the disc when playing and lifts **off** when paused. |
| 🔔 | **Background media notification** | Real **Media3 MediaSessionService** notification (shade + lock screen) with Play/Pause, Previous, Next, seek/progress, title, artist, artwork. Tapping opens Now Playing. |
| 🎚️ | **Real controls** | Play/Pause, Previous, Next, smooth seek/scrub, shuffle, repeat (off/all/one), favorite. |
| 📚 | **Library** | MediaStore scan with tabs: **Songs, Albums, Artists, Favorites, Recently Played, Playlists**. |
| 🕘 | **Recently Played** | Auto-records on play start, **deduped**, most-recent-first, **capped at 150** (oldest evicted). |
| 🔎 | **Search** | Real-time filter by **title / artist / album** with clear (`X`) and friendly empty states. |
| 🗂️ | **Playlists** | Create, add/remove songs, open & play/queue a playlist into the active session. |
| ↕️ | **Sorting** | Date added (newest/oldest) and A–Z / Z–A, **persisted** across restarts. |
| 🎧 | **Mini-player** | Pinned across Library/Search with art, title, artist, Play/Pause; tap to expand. |
| 📜 | **Up Next queue** | Bottom sheet showing the active queue; tap any track to jump. |
| 🖼️ | **Fallback artwork** | If a track has no embedded art, a deterministic icon from `icons/` is picked per track (no flicker) and used everywhere. |
| 🌫️ | **Ambient background** | Blurred album-art backdrop for the Now Playing screen. |

---

## 🧭 App Flow

```mermaid
flowchart LR
    A[Library / Search] -->|tap song| B[PlayerViewModel\nsingle PlayerUiState]
    B -->|queue + commands| C[PlaybackController\nMedia3 MediaController]
    C --> D[PlaybackService\nMediaSessionService + ExoPlayer]
    D -->|system notification\nlock screen controls| E[Android Media Session]
    C -->|state flows| B
    B -->|Compose state| F[Library / Search / Mini Player]
    B -->|Compose state| G[Now Playing\nCassette or CD face]
    G -->|Queue sheet| H[Jump to track]
    B -->|persist| I[SharedPreferences\nface, favorites, sort, history, playlists]
```

---

## 🧱 Project Structure

```text
app/src/main/java/com/example/mymusic/
├── MainActivity.kt                 # Entry, permissions, navigation scaffold
├── Song.kt                         # Song model + MediaStore/album-art URI helpers
├── player/
│   └── PlaybackService.kt          # Media3 MediaSessionService (notification + session)
└── ui/
    ├── ArtworkResolver.kt          # Deterministic fallback art from packaged icons/
    ├── PlaybackController.kt       # Media3 MediaController: queue/seek/next/prev/shuffle/repeat
    ├── ViewModel.kt                # PlayerViewModel + single PlayerUiState (StateFlow)
    ├── PlayerViewModelFactory.kt   # ViewModel factory
    ├── SongRepository.kt           # MediaStore audio scan/query
    └── screens/
        ├── HomePage.kt             # Library tabs, sort, playlists, mini-player, empty states
        ├── SearchScreen.kt         # Real-time local search
        └── NowPlayScreeen.kt       # Now Playing faces, controls, progress, queue sheet
```

---

## ⚙️ How it works (simple & clean)

- `SongRepository` reads local audio from **MediaStore**.
- `PlaybackService` is a **Media3 `MediaSessionService`** owning the **ExoPlayer** session — this is what powers the system notification/lock-screen controls and background playback.
- `PlaybackController` connects a **Media3 `MediaController`** to that session and exposes queue/transport/position state.
- `PlayerViewModel` holds one **`PlayerUiState`** (`StateFlow`) and simple actions. Compose screens render from state only.
- `ArtworkResolver` maps a track to its embedded art or a deterministic fallback drawable from `icons/`.
- Persistence uses **SharedPreferences** (face, favorites, sort, recently-played ids, playlists as JSON).

---

## ▶️ Run it

1. Open the project in **Android Studio** (JDK 17 recommended for the Gradle/AGP setup).
2. Use a device/emulator on **Android 14+ (API 34+)** (`minSdk = 34`).
3. Grant **Audio / Music** permission (and **Notifications** on Android 13+ for the media notification).
4. Build & run:

```powershell
.\gradlew.bat assembleDebug
```

> 📖 Need setup/troubleshooting help? See **[HELP.md](./HELP.md)**.

---

## 🔒 Privacy & repo notes

- The app reads **local device audio** (`READ_MEDIA_AUDIO`). No accounts, no network playback, no analytics.
- Local/sensitive machine files (e.g. `local.properties`, keystores, `.env`, IDE/private caches, build outputs) are **gitignored** and not pushed.
- `icons/` source images are packaged into `res/drawable-nodpi/` as deterministic fallback artwork.

---

## 🤝 Contributing

Ideas and PRs are welcome. Please read [HELP.md](./HELP.md) for local setup, and keep changes small, readable, and consistent with the existing Compose/ViewModel structure.

<p align="center">
  <img src="https://capsule-render.vercel.app/api?type=waving&color=0:0b0c0e,40:1a1d22,100:0b0c0e&height=110&section=footer&text=&fontSize=0&animation=twinkling" alt="footer wave" />
</p>

<p align="center">Made with ♪ by <a href="https://github.com/Debastab0-2107">Debastab Das</a> · assisted by Claude Code</p>
