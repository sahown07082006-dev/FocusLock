<div align="center">

# FocusLock

**Intentional, offline-first focus sessions with commitment protection.**  
*নিজের সময় নিজের হাতে নিন — সম্পূর্ণ অফলাইন ও ব্যক্তিগত ফোকাস গার্ড।*

[![Latest Release](https://img.shields.io/github/v/release/sahown07082006-dev/FocusLock?color=315C40&label=Download%20APK&style=flat-square)](https://github.com/sahown07082006-dev/FocusLock/releases/latest)
[![Platform](https://img.shields.io/badge/Platform-Android_8.0+-3DDC84?style=flat-square&logo=android&logoColor=white)](https://android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.20-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)

<br/>

[English](#overview) • [বাংলা](#সংক্ষিপ্ত-পরিচিতি) • [Screenshots](#screenshots--স্ক্রিনশটসমূহ) • [Features](#key-features) • [Privacy](#privacy--transparency) • [Download](#installation)

</div>

---

## Overview

**FocusLock** is an offline-first, native Android application engineered to help individuals reclaim attention from habitual digital distractions. By enforcing strict local commitment boundaries, FocusLock eliminates impulsive exits during active focus windows while keeping essential communication and emergency utilities fully accessible.

Unlike conventional screen-time blockers, FocusLock requires no cloud accounts, serves no advertisements, and runs without background telemetry. Everything operates directly on your device.

---

## সংক্ষিপ্ত পরিচিতি

**FocusLock** একটি সম্পূর্ণ অফলাইন, প্রাইভেসি-ফার্স্ট অ্যান্ড্রয়েড অ্যাপ্লিকেশন যা মনোযোগের বিভ্রান্তি কমিয়ে গভীর কাজে মনোনিবেশ করতে সাহায্য করে। অ্যাপটি সক্রিয় সেশন চলাকালীন বিভ্রান্তিকর অ্যাপগুলো স্থানীয়ভাবে ব্লক করে এবং প্রস্থান ঠেকাতে কড়া প্রোটেকশন গার্ড পরিচালনা করে। একই সাথে জরুরি কল, মেসেজ এবং কাজের টুলগুলো যেকোনো সময় ব্যবহারের জন্য উন্মুক্ত রাখা যায়।

---

---

## Screenshots / স্ক্রিনশটসমূহ

<div align="center">

| Home (হোম) | Active Session (সক্রিয় সেশন) | Routines (রুটিন) |
|:---:|:---:|:---:|
| <img src="docs/screenshots/01_home.png" width="230"/> | <img src="docs/screenshots/03_active_session.png" width="230"/> | <img src="docs/screenshots/04_routines.png" width="230"/> |

| Routine Editor (এডিটর) | App Whitelist (অ্যাপ বাছাই) | Insights (বিশ্লেষণ) |
|:---:|:---:|:---:|
| <img src="docs/screenshots/05_routine_editor.png" width="230"/> | <img src="docs/screenshots/06_app_picker.png" width="230"/> | <img src="docs/screenshots/07_insights.png" width="230"/> |

| Progress & Tower (টাওয়ার) | Strict Protection (কঠোর মোড) | Settings (সেটিংস) |
|:---:|:---:|:---:|
| <img src="docs/screenshots/08_progress_tower.png" width="230"/> | <img src="docs/screenshots/10_strict_mode.png" width="230"/> | <img src="docs/screenshots/09_settings.png" width="230"/> |

</div>

---

## Key Features

### 1. Flexible Focus Sessions & Live Preview
- **Interactive Watch Dial & Tick Ruler:** Effortlessly set timers from 5 to 120 minutes with continuous haptic feedback.
- **Extended Commitments:** Supports manual durations from 1 minute up to 72 hours (3 days).
- **Live Finish Time Preview:** The dial dynamically computes and displays the exact completion time (e.g., `Ends 5:45 AM`) as you rotate.
- **Essential Apps Whitelist:** Select which productivity tools stay accessible before beginning; whitelisting locks down once a session starts.

### 2. Strict Mode & Anti-Tamper Shields
- **Emergency Exit Lock:** Disables early parachute exits during active blocks, holding you accountable to your scheduled commitment.
- **Zero-Gap Uninstall Shield:** Protects FocusLock's App Info, Accessibility toggle, and uninstall dialogs for a configurable duration (1 hour to 15 days), locking the screen via Device Admin upon tamper detection.
- **Shade & Power-Menu Interception:** Closes unauthorized notification panel expansion while unlocked and intercepts system power-down dialogs.

### 3. Automated Routines & Schedule Locks
- **Scheduled Focus Blocks:** Automatically trigger recurring sessions for work, study, or sleep based on specific weekdays and times.
- **Routine Locks:** Prevent disabling or modifying critical routines for up to 15 days.
- **Doze Resilience:** Leverages exact alarm scheduling to guarantee timely triggers even under battery-saving Doze states.

### 4. Seamless Bilingual Architecture (English + বাংলা)
- Native language toggle in Settings (System / English / বাংলা) with zero font jitter.
- Timer readouts strictly adhere to crisp `0-9` numerals in both languages for clean, jump-free rendering.
- Contextual guided tours (`?`) and detailed configuration sheets (`ⓘ`) are completely bilingual.

### 5. Insights & Focus Tower
- 7-day and 14-day interactive bar charts for monitoring daily focus consistency.
- **Focus Tower:** Each qualifying focus day builds a distinct architectural floor, encouraging sustained habit formation.
- Independent tracking for single-day focus records and continuous daily streaks.

### 6. Seamless In-App Updates
- Built-in GitHub Release verification without exposing users to technical repository interfaces.
- Downloads signed APK releases and initiates native package installation entirely in-app.

---

## Privacy & Transparency

FocusLock is engineered from the ground up to respect digital autonomy:

- **100% Local Storage:** Session records, routine schedules, and preferences are stored exclusively in a local SQLite database.
- **Zero Content Scraping:** The Accessibility Service only monitors foreground package identities to detect blocked apps. It never logs keystrokes, messages, or screen text.
- **Restricted Network Usage:** Internet access is never utilized in the background; it is only activated upon user request when verifying GitHub releases or submitting feedback.

---

## Permissions & Technical Rationale

| Permission | Technical Requirement |
| :--- | :--- |
| `BIND_ACCESSIBILITY_SERVICE` | Instantly detects foreground package changes to redirect distracting apps and prevent tampering with protection settings. |
| `SYSTEM_ALERT_WINDOW` | Renders a lightweight, native focus overlay over blocked apps during active sessions. |
| `BIND_DEVICE_ADMIN` | Provides `lockNow()` capability to immediately secure the device screen when settings tamper is detected during lock periods. |
| `POST_NOTIFICATIONS` | Displays continuous countdowns and alerts users if system battery managers pause background protection. |
| `SCHEDULE_EXACT_ALARM` | Ensures repeating routines fire on time across Android 12+ Doze states. |

---

## Installation

1. Navigate to the [Releases](https://github.com/sahown07082006-dev/FocusLock/releases/latest) section.
2. Download the signed `app-release.apk` asset.
3. Install the package on your Android device (Android 8.0+ / API 26 or higher).
4. Follow the initial guided setup to configure essential permissions.

---

## Technical Specifications

- **Language:** Kotlin 2.0 (Coroutines, StateFlow)
- **UI Framework:** Jetpack Compose with Material 3 Design
- **Architecture:** Clean Architecture + Unidirectional Data Flow (UDF)
- **Storage:** Native SQLite (`SQLiteOpenHelper`) + SharedPreferences
- **Code Optimization:** R8 shrinking, resource pruning, and ProGuard keep-rules
- **Min SDK:** 26 (Android 8.0) | **Target SDK:** 34 (Android 14)

---

## License & Credits

FocusLock is an open-source productivity initiative developed with dedication by **[Shawon](https://github.com/sahown07082006-dev)**.  
Licensed under the open-source community standards. Contributions and feedback are welcome.
