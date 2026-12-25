# Strawbie: Study With Me (Android)

A cozy, private, **100% offline-ready** AI study companion built with **Kotlin + Jetpack Compose + Material 3**, designed from [Strawbie_Android_App_Blueprint.md](docs/Strawbie_Android_App_Blueprint.md) and tested for **Samsung Galaxy M34 (One UI 8.5 / Android 16)**.

## Download & Install Latest APK

Go to the [`version/`](version/) folder and tap the latest `.apk` file to download and install directly on your phone.

- **Latest build:** `version/focus-lab-v0.7.0-phase4-locket.apk` (`versionCode = 6` — seamless in-place **Update** over v0.2.0–v0.6.0!)
- **All 4 Blueprint Phases Complete:** Studio UI + Timer + My List (4 AM reset) → Offline Radio + Local Library + YouTube Queue + Rewards/Streaks/Landscape Inspector → Gemini 2.5 Flash Multimodal AI Tutor + Voice Barge-In + Tool-Calling + Memory Manager → **Locket App Blocker (1 ◈ early unlock) + Home Screen Widgets**.
- **Cloud Stack:** Connected to free **Google Cloud Starter Tier** project **`brilliant-deployment-v3zd3`** (`asia-south1`) — Firebase Auth + named **Firestore Enterprise** database **`focus-lab-db`**.

## Completed Features

### Phase 1 — Core UI & Local Productivity
- **Room-First Glassmorphism Hub:** Full-bleed illustrated anime study room with translucent frosted glass overlays, ambient floating particles, and smooth **Study Mode / Chill Mode** crossfade.
- **Onboarding & Safety:** Instant start (no account needed), display name greeting, language selector, mandatory **13+ age gate**, AI character disclosure, and one-tap notification prompt.
- **Glass Focus Timer:**
  - Standard Pomodoro (`15/3`, `25/5`, `50/10`, and **Custom** Focus/Break sliders) + **Open-Ended** count-up timer.
  - Persistent **Foreground Service Ongoing Notification** with live countdown/progress, Pause/Resume/Stop controls, gentle vibration, and completion alerts.
- **Daily Task List ("My List"):**
  - Automatic **4:00 AM local time** day rollover (late-night studying stays on the same day).
  - Warm rotating greeting from Strawbie, custom emoji picker, local AlarmManager task reminders, celebratory sparkle burst on completion, and **Undo** toast on delete.
- **100% Offline Storage:** Room local database + DataStore Preferences (no internet permission requested in Phase 1–2).

### Phase 2 — Audio & Gamification
- **Strawbie Radio (24/7 Offline Dreamwave / Lo-Fi):**
  - Powered by **AndroidX Media3 (ExoPlayer)** with `MediaSessionService` for seamless background playback, lock-screen media controls, and automatic audio-focus pause/resume on calls.
  - **6 bundled original lo-fi tracks** encoded as compact stereo OGG Vorbis (2 unlockable in the Shop!).
  - **Smart Shuffle** plays every unlocked track once before repeating and weights future plays using your Like/Skip signals.
- **Strawberry Economy & Streaks:**
  - Earn **+1 🍓** per completed task, **+1 🍓** per finished focus block, and **+1 🍓** daily streak bonus (daily cap: **20 🍓/day**).
  - Tracks **Current Streak**, **Best Streak**, and **This Week's 7-day activity**.
  - Milestones at **Day 7, 30, 100, and 365** unlock permanent badges, celebration cards, and bonus Strawberries.
- **Shop, Inventory & Full-Screen Landscape Room Inspector:**
  - Spend Strawberries on **Featured Drops**, **Desk Items** (retro record player, vanilla candle, mini sakura bonsai, hanging fern, cloud headphones, strawberry poof), **Charms**, **Bonus Songs**, and **Room Themes** (Golden Afternoon, Midnight Rain, Sakura Dawn, Matcha Café).
  - Tap the room preview in **Rewards** to open the **full-screen landscape interactive room** and tap any placed item to inspect its details.

### Upcoming Roadmap
- **Phase 3:** Gemini Multimodal chat (`+` camera/gallery/PDF), persistent "What Strawbie Remembers" memory manager, and real-time voice-to-voice tutoring with tool-calling.
- **Phase 4:** Locket App Blocker (`UsageStatsManager` + `AccessibilityService` with 1 🍓 early-unlock penalty), Jetpack Glance home screen widgets, and optional Google Sign-In cloud sync.

## Project Structure
```text
app/src/main/java/com/strawbie/study/
├── data/
│   ├── db/           # Room entities, DAOs, SeedCatalog, StrawbieDatabase
│   ├── prefs/        # DataStore UserPreferencesRepository
│   └── repository/   # StrawbieRepository (4 AM rollover, cap, streaks, shop, shuffle)
├── service/          # FocusTimerService, StrawbieRadioService, TaskReminderReceiver
├── ui/
│   ├── components/   # GlassCard, GlassPill, RoomBackdrop, CelebrationBurstOverlay
│   ├── screens/      # Onboarding, RoomHub, Rewards, RoomInspector, Settings
│   ├── theme/        # Study/Chill glass palettes & typography
│   └── MainViewModel.kt
└── util/             # DayKeyHelper (4:00 AM rollover & formatting)
version/              # Exported installable APKs for direct download to phone
```
