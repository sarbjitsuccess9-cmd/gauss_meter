# Privacy Policy — Gauss Power

**Effective Date:** November 29, 2026

## 100% Offline Guarantee — Nothing Leaves Your Device

Gauss Power is designed from the ground up to operate **completely offline**.

### Data We Collect
**None.** Gauss Power does not collect, transmit, sell, or share any personal data, device identifiers, location data, usage analytics, crash reports, or sensor readings.

### Network Access & Third-Party SDKs
- Gauss Power does **not** request the `INTERNET` permission.
- Gauss Power contains **no** advertising SDKs, **no** analytics trackers, and **no** networking libraries.

### Local On-Device Storage
- **Saved Readings:** When you tap **SAVE**, your timestamped magnetic field reading and optional note are stored strictly in a local Room SQLite database on your device. You can delete individual entries or clear all entries at any time inside the app.
- **Preferences & Calibration:** Your unit selection, filter settings, audio settings, theme, and custom per-axis calibration values are stored locally using Android DataStore Preferences.
- **CSV Export:** If you choose **Export CSV**, the app creates a temporary CSV file in its private cache folder and hands it to the Android system share sheet so you can choose where to send or save it. Gauss Power never transmits this file itself.

### Permissions Used
- `VIBRATE` (optional): Tactile button click feedback and alarm pulses.
- `HIGH_SAMPLING_RATE_SENSORS` (optional, Android 12+): Higher magnetometer sample rate when AC mode is active.
- No camera, microphone, location, contacts, or external storage permissions are requested. (Optional flashlight blink uses Android's zero-permission `CameraManager.setTorchMode` API.)

### Contact
If you have questions about this privacy policy, you may inspect the complete app source code or contact the app publisher through the Google Play Store listing.
