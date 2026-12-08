# WiFi Repeater — LocalOnlyHotspot Test v0.2

This diagnostic requests Android `WifiManager.startLocalOnlyHotspot()` while the phone is connected to upstream Wi-Fi.

**This is not an internet repeater yet.** LocalOnlyHotspot creates a local network and does not forward upstream internet.

## Test on Samsung SM-A705FN
1. Install the APK.
2. Turn mobile data OFF in Quick Settings.
3. Connect to the Wi-Fi router you want to extend.
4. Confirm the phone is connected before opening the app.
5. Open the app and grant Location permission.
6. Tap **Request test hotspot**.
7. Wait for `HOTSPOT STARTED`.
8. Check whether the upstream Wi-Fi remains connected.
9. If the hotspot starts, try connecting a second phone using the displayed SSID/password.
10. Tap **Refresh network status**, then copy the full status and log.
11. Tap **Stop test hotspot** when finished.

## Interpretation
- Hotspot starts and active network remains Wi-Fi: promising STA+AP behavior through this API.
- `ERROR_INCOMPATIBLE_MODE`: Android/vendor Wi-Fi stack rejected the combination.
- Hotspot starts but upstream Wi-Fi disconnects: this API path does not achieve the required concurrency on this firmware.
- A client joining proves only local hotspot operation, not internet forwarding.

The app does not configure NAT, VPN, routing, or mobile data.
