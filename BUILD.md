# Build quick start

Needs: JDK 17+ and the Android SDK (easiest: install Android Studio and open this folder).

Command line:
    ./gradlew :app:assembleDebug        (Windows: gradlew.bat :app:assembleDebug)
APK: app/build/outputs/apk/debug/app-debug.apk

Release (Google Play):
    keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
    export KEYSTORE_PATH="$(pwd)/my-upload-key.jks" STORE_PASSWORD=... KEY_PASSWORD=...
    ./gradlew :app:bundleRelease

Notes
- applicationId is com.gausspower.meter (change it in app/build.gradle.kts BEFORE first publishing; it is permanent after).
- debug.keystore is a throwaway debug key; never use it for Play releases.
