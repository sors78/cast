# Cast — Screen Mirror (Android)

Android companion app for Samsung Galaxy phones and Sony BRAVIA TVs. Package: `com.ilink.cast`.

## Current functionality
- Local UPnP/SSDP discovery of TVs and media renderers.
- Displays discovered device names, IP addresses and service information.
- Opens Android wireless display / Cast settings when available.
- Provides Samsung Smart View and Sony BRAVIA Screen mirroring instructions.
- No TV-side app, account, analytics, ads or developer backend.

## Important protocol limits
This app is currently a **discovery and system-launch companion**, not a standalone Miracast transmitter, Google Cast sender, or DLNA media player. Miracast screen transmission is delegated to Samsung's privileged Smart View system UI. A third-party app cannot make a TV support Miracast or Cast if its firmware lacks a compatible receiver.

DLNA/UPnP discovery does not mirror the phone screen. Google Cast requires a Cast receiver on the TV/network. Miracast commonly uses Wi-Fi Direct and may not remain on the same router Wi-Fi connection.

## Use on Samsung Galaxy S23 / S23 Ultra
1. Install the APK artifact from GitHub Actions (instructions below).
2. On the TV, open **INPUT → Screen mirroring** if the model has that option.
3. On the phone, open Quick Settings and tap **Smart View**.
4. Select the TV and approve the connection.

## Build APK on GitHub
1. Push the project to the `main` branch.
2. Open **Actions → Build Cast APK**.
3. Wait for the workflow to finish.
4. Open the successful run and download artifact **Cast-debug-APK**.
5. Extract the ZIP and install `app-debug.apk` on the phone.

## Local build
Requirements: JDK 17+, Android SDK Platform 35, Build Tools 35.0.0, Gradle 8.9+.
Run: `gradle assembleDebug`.
APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Privacy
No cloud service or telemetry is used. Network discovery is local. The app does not capture screen/audio. Debug builds are for personal testing; use a protected release signing key for public releases. Never commit signing keys or passwords.
