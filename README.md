# AndroidTools — Android utility apps

This repository contains two independent Android apps. They build as separate APK artifacts.

## 1. Quick OCR (existing)
- Floating OCR bubble using Android overlay permission.
- Android MediaProjection screen capture.
- Drag-to-select rectangular crop.
- Local Tesseract OCR with English + Russian language data.
- Automatically copies recognized text to the clipboard.
- Screenshots are not saved to the gallery.

Source module: `app/`

## 2. Freeform Launcher (new)
A helper for trying to open installed apps in Android freeform / floating-window mode without cloning them.

Features:
- Lists installed apps that have a launcher activity, with search.
- Uses Shizuku to run the required shell commands after the user explicitly grants permission.
- Offers commands to enable Android freeform support and force-resizable activities.
- Starts the selected app with Android windowing mode 5 (freeform).

### Important limitations
- Install and start **Shizuku** separately. On non-rooted devices, Android 11+ can start it through Wireless debugging; Shizuku must be restarted after a reboot.
- This app does not root the phone and does not bypass Android security by itself.
- Android manufacturers may disable freeform mode or ignore the launch windowing mode.
- Some apps (including games) may refuse resizing, render incorrectly, or be blocked by the system. Roblox compatibility is not guaranteed until tested on the target phone.
- Some devices require enabling the related Developer options and rebooting after the settings change.
- ADB/Shizuku permissions vary by Android version and manufacturer.
- The app does not clone, modify, or sign into other apps.

Source module: `floatingwindow/`

## Build APKs (phone-friendly)
1. Open the repository's **Actions** tab.
2. Run **Build Android apps** (or push a commit to `main`).
3. Open the completed workflow run.
4. Download the artifact you need:
   - `QuickOCR-debug` — existing OCR app.
   - `FreeformLauncher-debug` — new floating-window helper.
5. Extract the APK from the downloaded ZIP and install it.

Both APKs are built independently; changing Freeform Launcher does not remove Quick OCR.
