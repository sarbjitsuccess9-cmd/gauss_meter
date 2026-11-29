# Gauss Power

**Gauss Power** is a 100% offline Android magnetic field tester styled and engineered like a dedicated hardware bench instrument. It uses your phone's internal magnetometer (`TYPE_MAGNETIC_FIELD` and optional `TYPE_MAGNETIC_FIELD_UNCALIBRATED`) to drive a real-time 60 fps phosphor ECG-style waveform monitor, an 18-segment LED bar graph with peak hold, physical status & level lamps, a magnetic vector compass, and a real-time procedural `AudioTrack` sound synthesizer.

---

## Key Features

- **100% Offline & Zero Telemetry**: No `INTERNET` permission, no network libraries, no ads, no analytics.
- **Core Magnetic Maths**: Computes Euclidean magnitude `√(x² + y² + z²)` in µT (`1 G = 100 µT`, `1 mG = 0.1 µT`), auto-captures local background baseline (`|magnitude − baseline|`) with one-tap **SET BASELINE** and a **Raw Absolute** option, adjustable exponential low-pass smoothing (`τ`), configurable numeric refresh rate, and running `MIN / AVG / MAX` stats.
- **60 fps Phosphor ECG Monitor**: Synthesizes an ECG-style waveform on Compose `Canvas` sweeping left-to-right with a fading phosphor tail and soft decorative pulse glow. Colour scale goes from red (weak) through amber and yellow to bright green (strong / `MAX FIELD` check badge) — representing magnetic field strength only, not a health reading. Flip anytime to **XYZ Scope** or **3-Speed Time Graph (5s / 15s / 60s)**.
- **Real-Time Procedural Audio (`AudioTrack`)**: Zero bundled audio files. Supports **Continuous Tone** (logarithmic 150 Hz–3000 Hz glide), **Heartbeat Beep** (synced to every ECG R-peak), **Geiger Tick** (stochastic clicks scaled to strength), silence floor threshold, strong-field alert tone, audio focus handling, and automatic mute/stop on pause or screen lock.
- **Hardware Lights & Controls**: 18-segment Red→Amber→Yellow→Light Green→Bright Green LED bar graph with 3-second Peak-Hold LED, `WEAK / LOW / MEDIUM / HIGH / STRONG` lamps, compact status lamps (`SNSR / CAL / HOLD / MUTE / AC / ALERT`), optional vibration pulses & zero-permission `CameraManager` torch blink, outward-rippling magnetic vector compass, compact rotary sensitivity knob (`x1, x2, x5, x10, x50`), and compact primary + secondary controls with a quick tools sheet.
- **AC Mode (For Indication Only)**: Per-axis AC RMS and a Hanning-windowed radix-2 FFT spectrum view with 50/60 Hz hum indication.
- **Calibration**: Interactive figure-8 guide, live sensor accuracy indicator, and persistent 1-point or 2-point per-axis calibration with factory reset.
- **Local Room Logging & DataStore Settings**: Save timestamped readings with optional notes to Room, search, delete, and export RFC-4180 CSV files via `FileProvider` and the Android share sheet (no storage permission required).

---

## Sensible Engineering Choices Made

1. **Zero-Permission Torch Blink**: Uses Android's `CameraManager.setTorchMode()` (API 23+), which does not require `CAMERA` permission.
2. **Zero-Permission CSV Export**: Writes CSV exports to private `cacheDir/exports/` and shares a temporary read-only URI through `androidx.core.content.FileProvider`.
3. **Default Audio Mode**: Defaults to `Heartbeat Beep` synced to the ECG R-peak with a `3.0 µT` silence floor so the meter stays quiet on a calm desk and comes alive near magnetic sources.
4. **Logarithmic Strength Mapping**: Uses `ln(1 + effective / k) / ln(1 + refMax / k)` combined with the rotary gain multiplier (`x1..x50`) so both subtle ~2 µT changes and strong >1000 µT magnets display clearly without saturating early.
5. **Reduced Motion Respect**: Reads `Settings.Global.ANIMATOR_DURATION_SCALE`; when reduced motion is enabled, strobing/flashing and synthetic noise jitter are suppressed and animation loops slow down cleanly.
6. **Clean 100% Offline Build**: Firebase, Retrofit, OkHttp, and Moshi are explicitly disabled in `app/build.gradle.kts` so no transitive `INTERNET` permission can enter the merged manifest.

---

## Build Commands

### Debug APK
```bash
gradle :app:assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

### Run Unit & Robolectric Tests
```bash
gradle :app:testDebugUnitTest
```

### Signed Release Android App Bundle (AAB) for Google Play
1. Generate an upload keystore (keep it safe and never commit it to Git):
   ```bash
   keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
2. Export signing credentials in your environment:
   ```bash
   export KEYSTORE_PATH="$(pwd)/my-upload-key.jks"
   export STORE_PASSWORD="your_keystore_password"
   export KEY_PASSWORD="your_key_password"
   ```
3. Build the signed release AAB:
   ```bash
   gradle :app:bundleRelease
   ```
Output AAB: `app/build/outputs/bundle/release/app-release.aab`

---

## Honest Limits

Consumer smartphone magnetometers are typically accurate only within a few µT and saturate near ±2000 µT. **Gauss Power is for indication only.** Keep strong magnets away from your device to avoid sensor saturation or calibration disturbance. Do not rely on this app to locate hidden wires, cameras, listening devices, ghosts, or safety hazards, and never use it for safety-critical measurements.
