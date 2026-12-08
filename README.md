# WiFi Repeater — Diagnostic build 0.1

This is the first diagnostic stage, not yet a working repeater. It checks Android's public STA+AP concurrency capability query and reports the active network and app-visible interfaces.

## Build
The GitHub Actions workflow builds a debug APK on push to `main` or manually from the Actions tab. Download the artifact named `WiFiRepeater-Diagnostic-debug`.

## Test on the Samsung SM-A705FN
1. Install the APK.
2. Keep mobile data OFF.
3. Connect the phone to the Wi-Fi network you want to extend.
4. Open the app and tap **Run diagnostics**.
5. Copy the full report and send it back.

The app does not enable hotspot, change network settings, use mobile data, or route traffic. No root is required.

## Important
`isStaApConcurrencySupported()` is a public Android API available from API 30. A reported positive capability is encouraging but is not proof that the vendor's hotspot/tethering implementation supports the desired repeater behavior. A negative result is also not absolute proof that no vendor-specific route exists.
