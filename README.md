# Stickman Me — Android Home-Screen Widget

A tiny living hand-drawn stickman sitting on textured paper (`#F5F3EB`, thick black ink, oversized cartoon eyes) built with **Kotlin + Jetpack Glance + WorkManager**.

## Features
- **Time-of-day routine**: Sleeping, Chai time, Deep work, Lunch, Debugging, Side project, Wind down.
- **Live GitHub activity**: Zero-auth fetch from `GET /users/ashadmuneer/events/public`, 7-day strip, streak flame, offline cache.
- **Battery reactions**: Sweating below 20%, plugged-in charging cable when charging.
- **Tap & long-press**: Tap stickman to bounce/wave and cycle funny dev one-liners; tap GitHub strip to open your profile; open settings from the launcher or widget config.
- **Dark paper mode**: `#1E1E24` dark card with white ink strokes.
- **Nice-to-haves included**: Weekend states (Saturday gaming, Sunday hammock), optional rainy-day umbrella (Open-Meteo free API), Share Widget as PNG button.

## Option A: Build an APK WITHOUT Android Studio (Free, ~3 minutes)
This project includes `.github/workflows/build-apk.yml` so GitHub builds your installable APK in the cloud:
1. Unzip `StickmanMe-Android.zip`.
2. Create a new repository on **github.com** and upload all extracted files (make sure the `.github` folder is included — or push with Git).
3. Open your repo's **Actions** tab → click **Build Stickman Me APK** → **Run workflow** (it also runs automatically on push).
4. Once green (~3 min), open the completed run and download **StickmanMe-debug-apk** at the bottom.
5. Unzip it on your Android phone, tap `app-debug.apk` to install (allow "Install unknown apps" if asked).
6. Long-press your home screen → **Widgets → Stickman Me** and drag **4×2** or **2×2**.

## Option B: Quick Setup in Android Studio
1. Extract `StickmanMe-Android.zip` and open the folder in **Android Studio Ladybug (2024.2+)** or newer.
2. Wait for Gradle Sync (requires JDK 17 and Android SDK 35). Min SDK is **26**.
3. Run on a physical Android phone or emulator (`app`).
4. On your home screen, **long-press → Widgets → Stickman Me** and drag either **4×2** or **2×2**.
5. Optional handwritten font: download **Patrick Hand** from Google Fonts, save as `app/src/main/res/font/patrick_hand.ttf`, and swap `Typeface.createFromAsset` inside `StickmanCanvasRenderer.kt`.

## How to Record a LinkedIn Demo
1. Open the **Stickman Me** app on your phone and tap the title **"Stickman Me"** **5 times** to unlock the hidden **Demo Recorder Debug Menu**.
2. Start Android's built-in Screen Recorder.
3. Cycle through 5 punchy states for a crisp **20-second vertical reel**:
   - **0–3s**: Chai time ("chai first, code later")
   - **3–7s**: Deep work → Debugging ("it worked on my machine")
   - **7–11s**: Commit shipped confetti ("commit shipped ✓")
   - **11–15s**: Low battery → Charging cable
   - **15–20s**: Tap the stickman twice on the home screen to show the bounce & dev one-liner!
4. Export a clean high-res still via **Share PNG** for the LinkedIn carousel cover image.

## Privacy & Simplicity
No login. No API keys. No analytics. Everything stays on-device except the public GitHub events fetch (and optional Open-Meteo rain check).
