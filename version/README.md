# Focus Lab Android APK Releases

Direct downloadable APKs tested for **Samsung Galaxy M34 (One UI 8.5 / Android 16)**.

> **Seamless In-Place Updates:** Every APK keeps the exact same package ID (`com.strawbie.study`), committed signing certificate (`app/debug.keystore`, SHA-256 `6D:7E:A8:6E:...`), and strictly incremented `versionCode`. Installing a newer APK shows **Update** and keeps all your data via safe Room migrations.

## Latest Version
- **`focus-lab-v0.7.0-phase4-locket.apk`** (`versionCode = 6`) — **Phase 4 Complete:** **Locket App Blocker** (`AccessibilityService` + focus shield + **1 ◈ Spark** early-unlock penalty + Focus Block auto-unlock on Break & Indefinite modes + searchable installed app picker) and **2 live Android Home Screen Widgets** (Focus Timer quick controls & My List + Streak). Zero Room schema changes — all existing data stays intact!

## Previous Versions
- `focus-lab-v0.6.0-phase3-ai.apk` (`versionCode = 5`) — Phase 3 Gemini multimodal AI Tutor, voice barge-in, tool-calling, Memory manager.
- `focus-lab-v0.5.0-cloud-sync.apk` (`versionCode = 4`) — Firebase Auth & Firestore Enterprise (`focus-lab-db`) cloud sync.
- `focus-lab-v0.4.0.apk` (`versionCode = 3`) — Dynamic themes, animations, local music, YouTube queue, Zen/landscape, Todoist sync, email auth.
- `strawbie-v0.3.0-custom-lab.apk` (`versionCode = 2`) — 6 custom hardware studio scenes & microchip logo.
- `strawbie-v0.2.0-phase1-2.apk` (`versionCode = 1`) — Initial Phase 1 & Phase 2 release.

## Changelog

### v0.4.0-focus-lab (versionCode 3)
1. **Local Music Library:** Pick & play MP3/M4A/FLAC/WAV/OGG songs directly from your phone storage (100% offline, zero ads).
2. **YouTube Link & Playlist Queue:** Paste any YouTube video or playlist link to queue and play inside the official privacy-enhanced embed player (note: YouTube controls ads unless using YouTube Premium; local songs remain 100% ad-free).
3. **Dynamic Background-Matched Theme:** Completely removed the strawberry theme (`Focus Lab` name, `◈ Sparks` currency) — every glass card, button, focus ring, slider, and tab dynamically matches the active scene photo's color palette.
4. **Minimal / Zen Mode:** Tap the fullscreen icon in the Studio header to hide everything except the full-bleed animated background + clean floating clock/timer on the side (tap swap button to move Left/Right).
5. **Automatic Landscape Mode:** Tilting your phone auto-rotates into a responsive two-pane Studio layout (live animated scene on left, timer & tasks on right).
6. **Todoist Two-Way Sync:** Connect your Todoist API token in **Profile → Todoist Two-Way Sync** — creating, completing, or deleting tasks updates both apps automatically.
7. **User-Specific Login & Spreadsheet Export:** Salted SHA-256 Email Sign-Up / Sign-In accounts + Guest option, plus one-tap **Export CSV Sheet** (opens cleanly in Google Sheets & Excel). *(Live Google Sign-In OAuth & cloud sync require a connected Google Cloud / Firebase project.)*
8. **Living Studio Animations:** Multi-frame pose animation loops for **Brick Loft Dawn** and **City Lights Focus** (loupe/coffee → thinking while spinning a pen → typing & switching tabs on laptop), plus rising coffee steam, blinking STM32 LEDs, laptop glow, and ambient particles.
