# HyperIsland Lite — No-root V2

Standalone Android overlay for Android 15 / HyperOS, without root or LSPosed.

## Included in V2
- Dynamic island-style black capsule with rounded corners and an expanded state.
- Incoming notification title and text, with tap-through to the originating app when supported.
- Media-session metadata and play/pause control for apps exposing an Android media session.
- Permission status screen and setup guidance for Xiaomi battery/autostart restrictions.

## Required setup
1. Enable **Notification access** for HyperIsland.
2. Allow **Display over other apps**.
3. On Xiaomi/HyperOS, enable autostart if available and set battery usage to unrestricted.
4. Play media or receive a notification to see the island.

No-root apps cannot hook SystemUI or replace the system status bar. Therefore the overlay can look and behave similarly, but cannot be identical to the original Xposed module or guarantee display over every system surface.

Build with `bash ./android/gradlew -p android/lite assembleDebug` from the repository root.
