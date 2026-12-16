# NOESIS — App & Shorts Blocker, Focus Timer, Tasks, Rich Notes & Cognitive Trainer

<p align="center">
  <b>100% Local &amp; Offline-First • Zero Accounts • Zero Telemetry • Native Android (Kotlin + Jetpack Compose + Material 3)</b><br/>
  YouTube / ReVanced &amp; Shorts Blocker • Pomodoro &amp; Deep Focus • Keep-Style Notes &amp; Neural TTS • Tasks &amp; Calendar
</p>

---

## ✨ What NOESIS Does

NOESIS is an all-in-one, local-first Android productivity and self-discipline suite designed to replace impulsive scrolling with deliberate focus and structured thinking — without subscriptions, cloud accounts, or background tracking.

### 🛡️ 1. App Blocker & Independent Shorts / Reels Shield
- **Smart App Blocker (YouTube, ReVanced / RVX, Social Media & Any App):** Blocks distracting apps across both **Personal** and **Android Work Profiles**, removes intercepted apps cleanly from Android Recents, and runs event-driven via `AccessibilityService` with near-0% idle battery drain.
- **Proof-of-Work Unlocking:** Earn access by completing focused timer sessions (cumulative daily threshold) or submitting work proof (optional BYOK AI Verifier or honor-system self-check).
- **Dedicated Shorts / Reels / TikTok Blocker:** Runs completely independently from the main app blocker. Targets **YouTube / ReVanced Shorts**, **Instagram Reels**, **TikTok**, **Facebook Reels**, and **Snapchat Spotlight** with three modes: *Always Blocked*, *Daily Allowance*, or *Unlock with Work*.
- **Rest Schedules, Weekly Breathers & Earned Vacations:** Configure weekly rest days, free hours per weekday, guilt-free breathers, and unlockable vacation days after consistent streaks.
- **Optional Scheduled Grayscale (Experimental):** Automatically monitors system Monochromacy / Color Correction inside selected apps after a chosen hour (supports hardware `Vol ↑ + ↓` shortcut enforcement or fully automatic switching if `WRITE_SECURE_SETTINGS` is granted via ADB).

### ⏱️ 2. Deep Focus & Pomodoro Timer + Real Ambient Soundscapes
- **Minimalist Chronograph Dial:** Responsive single-ring watch dial with tactile fluid slider (`5–90m` + custom up to `180m`), instant 1:1 drag response, customizable monochrome/accent palette, and live break adjustments (`-1m / +1m`).
- **Automatic Full-Screen AMOLED Zen Clock:** Switch between **Mechanical Split-Flap** and **Minimal** full-screen clocks while a session runs, plus sleek dark live notification controls.
- **Focus Protection Modes:**
  - **Strict Lock Mode:** Full-screen overlay that cannot be swiped away; early exit carries a configurable cooldown & threshold penalty.
  - **Flip-Phone Mode:** Keeps focus strictly phone-down (warns and pauses/stops if lifted face-up for 15 seconds).
  - **Do Not Disturb & Focus App Blocking:** Silences notifications and locks extra apps during active sessions.
- **Real-World Ambient Audio:** Download once and play offline in seamless loops — Rain, Thunderstorm, Ocean Waves, Forest Birds, Stream, Waterfall, Campfire, Summer Night, Clock, and White Noise — plus 1-tap music app launcher.
- **Complete Time Accounting:** Every session (including short or cancelled ones) logs cleanly to your Calendar alongside subtle break-time tracking.

### ✅ 3. Tasks, Daily Routines, Goals & Visual Calendar
- **Today Tasks:** Ultra-fast comma-list quick-add with automatic distinct contrasting colors, clear active/completed separator, and rollover for unfinished tasks.
- **Main Goals & Daily Routines:** Organize long-term pursuits and daily habits with Google Keep-style **12 adaptive colors + 6 scenic illustrated backgrounds**, directly linked to your Focus Timer.
- **Streak Flame & Calendar History:** Visual calendar tracking Focus timer sessions, routines, cognitive drills, and daily tasks day-by-day, with monthly & all-time statistics.
- **Opt-In Screen Time Analytics:** Logs daily app usage quietly on-device; hidden by default to avoid clutter and toggleable anytime in Settings.

### 📝 4. Keep-Style Rich Notes & Multilingual Neural TTS Studio
- **Rich Text & Media Editor:** Full-window keyboard-docked toolbar (`H1 | H2 | B | I | U | S`), interactive checklists, uncropped photo attachments with full-screen lightbox, finger-drawing canvas, colors, and scenic card backgrounds.
- **On-Device Neural TTS Reader:** Listen to any note hands-free with automatic mid-sentence language switching, per-language speed & pitch control, live spoken-text highlighting, Repeat modes (`Off / Sentence / Paragraph / Note`), and Sleep Timer.

### 🧠 5. Cognitive Practice Hub & Tools
- **Field Ops:** Built-in covert real-world observation & communication drills (editable and extensible) with a permanent debrief journal synced to the Calendar.
- **Argumentation & Frame Control:** Text X-Ray (spot logical fallacies and manipulation tactics directly in text), Frame Sparring dialogues, and Steelman drills — works offline out of the box and optionally expands with your own LLM API key (BYOK).
- **Forecast Calibration:** Log real-world predictions with confidence percentages and track your calibration curve over time.
- **Real Faces Emotion Lab:** Micro-expression and facial emotion recognition training.
- **Tools & Study Hub:** Customizable AI prompt shortcuts (Gemini, ChatGPT, Claude, DeepSeek, Perplexity, Grok), PDF reader with automatic page memory, and an integrated Chess trainer / ad-blocked Web Browser with native Back-gesture history.

### 🎨 6. Customization, Localization & 100% Lossless Auto-Backup
- **8 Themes & 7 Switchable Launcher Icons:** `Auto` (follows system theme), `Sky Light`, `Pure Black`, `Graphite`, `Light`, `Liquid Glass`, `Onyx`, `Latte`, plus 3 typography styles (`Modern`, `Book Serif`, `Mono`) and 7 adaptive app icons.
- **Multilingual UI:** Ships in **English** by default with built-in **Russian** localization switchable inside Settings.
- **Single-File Rolling Auto-Backup:** Automatically saves every setting, theme, font, goal/note color & background, rich-text formatting, embedded media, calendar log, Field Ops history, and forecast to `Android/media/com.noesis.app/noesis_backup.txt` for instant 1-tap restore.

---

## 🔑 Anti-Impulse Settings Guard — Default Master Key

To prevent impulsive *"just turn off the blocker for 5 minutes"* moments while keeping initial setup effortless:
- **First-time setup is completely unlocked** — configure your blocked apps, Shorts shield, unlock rules, and rest schedule freely.
- Once enabled, changing **blocking-critical settings** requires:
  1. Your **Master Key** — Default Key: **`NOESIS-GITHUB-FOCUS`** *(changeable anytime in Settings)*
  2. A freshly generated **9-character anti-autopilot code** (e.g., `X7m-K4q-R9p`).
- **Safe Recovery (Zero Lockout):** Forgot a custom key? Start the **15-minute cooldown reset** directly inside the unlock dialog to restore `NOESIS-GITHUB-FOCUS`.
- **Always Unlocked (No Key Required):** Daily Breathers (when scheduled), themes, fonts, icons, tabs, notes, tasks, and custom motivation quotes.

---

## 📲 Installing Sideloaded APK on Android 13+

Android 13+ restricts Accessibility permissions for APKs installed outside Play Store:
1. Download the APK from **Releases** and install it.
2. Open **NOESIS → Shield**.
3. If **Accessibility** appears greyed out: tap **App Info** inside the Permissions card → tap **`⋮` (top right)** → **Allow restricted settings**.
4. Return to Accessibility settings and enable **NOESIS**.

*(Optional)* For fully automatic Scheduled Grayscale without using the hardware shortcut, grant `WRITE_SECURE_SETTINGS` once via ADB:
```bash
adb shell pm grant com.noesis.app android.permission.WRITE_SECURE_SETTINGS
```

---

## 🛡️ Permissions & Privacy

NOESIS has **no backend server, no analytics SDK, and no user accounts**. All data stays strictly on your device.

| Permission | Purpose |
| :--- | :--- |
| `SYSTEM_ALERT_WINDOW` | Full-screen Focus Barrier, Strict Lock & Grayscale overlays |
| `BIND_ACCESSIBILITY_SERVICE` | Event-driven foreground detection, Shorts/Reels shield, Recents cleanup & Grayscale check |
| `PACKAGE_USAGE_STATS` | Local Screen Time calendar stats & fallback app monitoring |
| `QUERY_ALL_PACKAGES` | Listing installed apps across Personal & Work Profiles |
| `ACCESS_NOTIFICATION_POLICY` | Optional Do Not Disturb during active Focus sessions |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Prevents aggressive OEM killers from stopping the Accessibility Service |
| `WRITE_SECURE_SETTINGS` *(optional, ADB)* | Automatic system Monochromacy switching when manually granted |
| `INTERNET` / `ACCESS_NETWORK_STATE` | Strictly user-triggered actions: ambient audio downloads, Faces datasets, Chess/Web tab & optional BYOK LLM API |

---

## 🛠️ Build from Source

Requirements: **JDK 17**, **Android SDK 34**.

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

Windows PowerShell:
```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`

---

## 📄 License

MIT License — see [LICENSE](LICENSE).
