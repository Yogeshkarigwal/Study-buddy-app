# Strawbie: Study With Me — Complete Product, UI & AI Blueprint (Android)

> **Purpose:** This document is a complete reverse-engineered specification of **Strawbie: Study With Me** (reflecting v2.5.x), structured as an actionable blueprint for **Google Antigravity** agents to architect and build an Android equivalent.

---

## 1. Product Vision & Core Philosophy
Strawbie is a **cozy, private AI study companion**—not a social network. There are no public profiles, follower counts, leaderboards, or feeds. It combines six core pillars into one distraction-free space:
1. **Anime Desk Companion & Interactive Room**
2. **Real-Time Voice-to-Voice & Multimodal AI Tutor (with Memory & Tool Use)**
3. **24/7 Dreamwave / Lo-Fi Radio**
4. **Glass Focus Timer (Pomodoro & Open-Ended)**
5. **App Blocker ("Locket") with Economy Stakes**
6. **Daily Task List ("My List") & Gamified Strawberry Rewards**

---

## 2. Complete Feature Specification

### 2.1. Focus Modes
* **Study Mode:** Active focus session with timer, optional app blocking, task tracking, and study music.
* **Chill Mode:** Timer off, dimmed lighting in the room, just relaxing with Strawbie's music and casual chat.

### 2.2. Focus Timer ("Glass Focus Timer")
* **Modes:**
  * Standard Pomodoro / custom countdown blocks (Focus + Break intervals).
  * Open-ended timer that keeps counting until manually stopped.
* **Controls:** Set duration, press Play when ready, pause/stop.
* **Android System Integration (Dynamic Island Equivalent):**
  * Persistent **Ongoing Notification / Live Update** on the Lock Screen and status bar showing live countdown, current mode, and quick pause/stop controls.
  * Optional completion alerts for focus blocks and breaks (configurable in Settings > Notifications).

### 2.3. Daily Task List ("My List" / "Today's Focus")
* **Daily Reset:** Automatically refreshes at **4:00 AM** local time (so late-night studying past midnight still counts toward the current day).
* **Micro-interactions:**
  * Displays a short, warm greeting/line from Strawbie every time you open the list.
  * Support for task reminders, custom emojis, celebratory animation upon completion, and an **Undo** toast when deleting a task.
* **AI Sync:** Strawbie can read your list, check items off, or add new tasks during a voice call or text chat.

### 2.4. App Blocker ("Locket")
* **Functionality:** Locks user-selected distracting apps (social media, games, etc.) directly from the room screen.
* **Lock Modes:**
  * Lock for the duration of a focus block (automatically unlocks during breaks).
  * Lock indefinitely until manually unlocked.
* **Economy Penalty:** Unlocking blocked apps *early* costs **1 Strawberry** (if the user has one).
* **Android Implementation:** Uses Android `UsageStatsManager` + `AccessibilityService` (or `DevicePolicyManager` / overlay shield) to intercept blocked app launches and display a cozy Strawbie lock screen.

### 2.5. Strawbie Radio (24/7 Lo-Fi / Dreamwave)
* **Aesthetic:** Instrumental "dreamwave" / atmospheric lo-fi beats designed for deep concentration.
* **Playback Logic:**
  * Fits in a single compact card UI.
  * **Smart Shuffle:** Plays every track in the catalog before repeating a song.
  * Learns user preferences over time (like/skip signals).
  * Continues playing seamlessly in the background and resumes cleanly after voice calls end.

### 2.6. Economy, Rewards & Interactive Room
* **Currency — Strawberries (🍓):**
  * Earned by: completing a task (+1), finishing a focus timer (+1), maintaining a daily streak (+1).
  * Daily cap: Up to **20 Strawberries/day**.
* **Room & Inventory System:**
  * Spend Strawberries on desk items (record player, candle, mini-bonsai, plants, headphones, strawberry poof), charms, collectibles, new songs, and full room themes.
  * **Featured Drops:** New collectible items introduced periodically; past drops remain available in Collectibles.
  * **Interactive Room View:** Accessible from the top of the Rewards tab. Opens full-screen (rotates to landscape on phones so the user can see the entire room). Tapping any placed item displays its name and details.
* **Streaks & Milestones:**
  * A day counts when the user finishes at least 1 task OR 1 focus session (day rolls over at 4:00 AM).
  * Tracks Current Streak, Best Streak, and This Week's activity.
  * **Milestones:** Day 7, 30, 100, and 365 unlock shareable celebration cards, permanent milestone badges in Inventory, and bonus Strawberries.

---

## 3. AI Companion Architecture

### 3.1. Persona & Safety
* **Identity:** Cozy, encouraging anime artist & study buddy. Clearly disclosed as an AI character, not a real person.
* **Age Gate & Guardrails:** Minimum age **13+** enforced at onboarding. Automatically steers conversations toward safe-for-school / safe-for-work topics.

### 3.2. Real-Time Voice-to-Voice & Hands-Free Mode
* **Natural Conversation:**
  * Greets the user by name.
  * Displays a `"Thinking..."` indicator until she begins speaking.
  * **Barge-in / Interruption:** User can interrupt Strawbie mid-sentence (especially smoothly over Bluetooth earbuds/headphones).
  * Waits naturally for the user to finish their thought before replying.
  * Fast connection recovery on weak Wi-Fi; ending a call immediately halts audio.
* **Hands-Free Background Mode:** Users can lock their phone or minimize the app and keep talking to Strawbie while studying.
* **Voice Tool-Calling (Agentic Actions):** Strawbie has live context of the timer, radio, and task list. Users can say:
  * *"Start a 25-minute focus timer"*
  * *"Put on Strawbie Radio"*
  * *"Add 'Finish Chapter 4 notes' to my list"*
  * *"Check off Math homework"*

### 3.3. Multimodal Chat & Homework Help
* **Bottom Input Bar:** Always accessible from her room; supports typing, voice dictation, and a **`+` menu** for:
  * Camera (snap a photo of a homework problem)
  * Photo Gallery
  * File / PDF upload
* **Capabilities:** Step-by-step tutoring on any subject in any language.

### 3.4. Persistent Memory & Check-Ins
* **Memory Notes:** Automatically extracts and stores short notes from chats and voice calls (e.g., *"Studying for Calculus midterm on Friday"*) so the user never has to repeat themselves.
* **User Control:** Profile includes a **"What Strawbie Remembers"** screen where users can view, delete individual notes, or toggle Memory off completely.
* **Proactive Check-Ins (18+ only):** Optional feature where Strawbie may ask once about a past event (e.g., *"How did your exam go?"*). Can be disabled in Settings.

---

## 4. UI / UX Design System & Screen Map

### 4.1. Visual Style
* **Theme:** Soft, cozy, warm lo-fi aesthetic with **glassmorphism** (frosted translucent cards over the illustrated/animated anime room background).
* **Color Palette:** Warm cream/pastel strawberry accents (`#FF7B89`), soft twilight purples/indigos for Chill/Night mode, frosted white/dark glass overlays (`rgba(255,255,255,0.18)` with backdrop blur).
* **Typography:** Rounded, friendly sans-serif for headers/UI; clean legible font for chat and tasks.

### 4.2. Screen Hierarchy
1. **Onboarding & Welcome:** Language selector, 13+ age gate, instant start (no account required to start focusing; optional Google Sign-In for cloud sync & voice).
2. **Main Hub (Her Room — Default Launch Screen):**
   * Full-bleed cozy room background with Strawbie at her desk.
   * **Top Overlay:** Compact "My List" card / drawer.
   * **Center/Floating:** Glass Focus Timer card + single-card Strawbie Radio player + Locket (App Blocker) toggle.
   * **Bottom Bar:** Chat/Voice input bar with text field, dictation mic, live voice call button, and `+` attachment menu.
3. **Rewards & Room Customization Tab:**
   * Top preview of Your Room (tap to expand full-screen landscape inspector).
   * Streak tracker (Current / Best / This Week).
   * Shop (Collectibles, Featured Drops, Rooms, Songs) & Inventory (Badges, Charms, Items).
4. **Profile & Settings:**
   * Account sync (Google Sign-In).
   * "What Strawbie Remembers" (Memory manager).
   * Notifications (timer/break alerts, task reminders, 18+ check-ins toggle).
   * App Blocker permissions & Locket configuration.
5. **Android Home Screen Widgets:**
   * "My List" + Streak widget.
   * Quick Focus Timer widget.

---

## 5. Recommended Android Tech Stack (For Antigravity)

| Layer | Recommended Technology |
| :--- | :--- |
| **Framework** | **Kotlin + Jetpack Compose** (best for native App Blocker & Widgets) *or* **Flutter** (with Kotlin platform channels for App Blocking) |
| **AI Voice & Multimodal** | **Gemini Multimodal Live API** (WebSockets for low-latency voice-to-voice, barge-in, vision, and function calling) |
| **AI Memory Storage** | Local **Room DB** + **Firebase Firestore** (for cross-device sync) |
| **Audio / Radio** | **AndroidX Media3 (ExoPlayer)** with Foreground Service for 24/7 background playback & media controls |
| **App Blocker** | Android `UsageStatsManager` + `AccessibilityService` + `SYSTEM_ALERT_WINDOW` overlay |
| **Notifications / Live Timer** | Foreground Service + Rich Ongoing Notification |
| **Widgets** | Jetpack Glance (for Compose-based Android Home Screen widgets) |
| **Auth** | Firebase Auth (Anonymous start + Google Sign-In upgrade) |

---

## 6. Phased Build Plan for Antigravity Agents

* **Phase 1: Core UI & Local Productivity**
  * Build the Room-first main screen with glassmorphism theme.
  * Implement Glass Focus Timer (with Foreground Service notification), My List (with 4:00 AM reset & undo), and local Room DB.
* **Phase 2: Audio & Gamification**
  * Integrate Media3 ExoPlayer for single-card Strawbie Radio (non-repeating shuffle).
  * Build Strawberry economy, Streak logic, Inventory, and full-screen landscape Room inspector.
* **Phase 3: AI Companion (Text, Vision & Voice)**
  * Connect Gemini API for multimodal chat (`+` menu for camera/photos/files).
  * Add Gemini Live API for real-time voice-to-voice with interruption handling and tool-calling (timer, radio, tasks).
  * Implement "What Strawbie Remembers" memory extraction and management UI.
* **Phase 4: Native Android Power Features**
  * Build the Locket App Blocker (`UsageStatsManager` + `AccessibilityService`) with the 1-Strawberry early-unlock penalty.
  * Add Jetpack Glance Home Screen widgets and Google Sign-In cloud sync.