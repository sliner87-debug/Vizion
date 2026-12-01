# OmniCast Remote — Native Android APK Project
Preprogrammed for **onn. Powered by VIZIO 55" 4K UHD Smart TV** (`55S4V1` / `W4K55M-1030`, Vizio OS / SmartCast SCPL 3.7, Dolby Vision, DTS:X, WatchFree+).

## Included Features
- **Custom Universal Remote Studio**: Swap any two buttons, resize button width (`1x`–`4x`) & height (`Compact` to `Jumbo`), change button shapes (`Rounded`, `Pill`, `Circle`, `Square`, `Soft`), pick finishes, add/remove commands, and save layouts locally on your phone.
- **Search YouTube & Streams**: Dedicated search bar with streaming target selector (`YouTube`, `Netflix`, `Prime`, `Disney+`, `Hulu`, `Tubi`, `WatchFree+`, `All TV`), direct text injection, and recent search chips.
- **Vizio SmartCast Wi-Fi Control (HTTPS Port 7345)** with built-in **4-digit on-screen PIN pairing** and persistent `AUTH` token storage.
- **Automatic Local Wi-Fi Discovery** via Android `NsdManager` (`_viziocast._tcp.`) + SSDP.
- **Native 38kHz Infrared Blaster Support** (`ConsumerIrManager`) preloaded with Vizio `0x20DF` NEC IR codes (for phones with an IR emitter).
- **Direct App Launchers, Voice Commands, Haptic Feedback, & One-Tap Macros**.

## Option 1: Build APK in Android Studio (Local)
1. Open this folder in **Android Studio** (Ladybug / Jellyfish or newer, JDK 17).
2. Let Gradle sync automatically.
3. Click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Copy `app/build/outputs/apk/debug/app-debug.apk` to your Android phone and install it.

## Option 2: Build APK Automatically on GitHub (No Android Studio Required)
1. Create a new GitHub repository and upload the contents of this folder (including `.github/workflows/build-apk.yml`).
2. Open the **Actions** tab → click **Build OmniCast Onn 55S4V1 Android APK** → **Run workflow**.
3. Download the compiled `OmniCast-Onn-55S4V1-Remote-APK` artifact (`app-debug.apk`) directly onto your Android phone!

## Connecting to Your TV
1. Ensure your Android phone and your **Onn. 55S4V1 (`W4K55M-1030`)** are on the same Wi-Fi network.
2. In your TV settings, set **System → Power Mode → Quick Start** so the TV stays reachable over Wi-Fi.
3. Open the **Pair TV** tab in the app, tap **Scan Wi-Fi** (or enter your TV IP from `System → System Information`), tap **Request TV PIN**, and enter the 4-digit PIN displayed on screen.
