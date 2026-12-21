# Quick OCR — Android prototype

This is a native Android source project, not a prebuilt APK.

## Prototype features
- Floating OCR bubble using Android overlay permission.
- Android MediaProjection screen capture.
- Drag-to-select rectangular crop; rectangle expands in any direction from the initial touch point.
- Local Tesseract OCR with English + Russian language data.
- Automatically copies recognized text to the clipboard and shows "Copied!".
- Screenshots are not saved to the gallery.

## Limitations and testing status
This is an initial source prototype and has not been compiled or device-tested here. Android vendor restrictions, Android 14/15 MediaProjection rules, display cutouts, rotation, and overlay behavior may require adjustments. Protected/secure screens cannot be captured.

Tesseract language files (eng.traineddata and rus.traineddata) are downloaded on first OCR use. Recognition is local after download. The app needs internet for that initial download; files remain in app-private storage.

Do not treat this prototype as a verified release build.

## Build APK using GitHub Actions (phone-friendly)
1. Open the Actions tab.
2. Run "Build Quick OCR APK" (or push a commit to main).
3. Open the completed workflow run and download the QuickOCR-debug artifact.
4. Extract the APK from the downloaded artifact and install it on Android.

## Permissions
- Display over other apps (SYSTEM_ALERT_WINDOW).
- Screen capture permission (MediaProjection), requested by Android at runtime.
- Foreground service notification while screen capture is active.
- Internet for the initial download of the two OCR language files.
