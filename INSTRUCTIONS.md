# Instructions: finish the Drawing Wall TV app

A standalone Fire TV Cube app. Kids color a printed sheet, an iPhone or iPad on the same Wi-Fi
photographs it in Safari, and the drawing comes alive on the TV. No Mac, cloud or internet is
needed at runtime. Sideloaded, never published.

## Layout

- `app/`: Android only. One full-screen Activity starts the server and shows `/tv` in a WebView.
- `core/`: plain Kotlin, no Android imports. Scanner (OpenCV), storage and web server, tested on the Mac.
- `app/src/main/assets/www/`: the TV page and phone page. `tv.html` stays old-style JavaScript (ES5),
  because the Cube's WebView may be old.
- `drawing-wall/`: the original Python app and the reference for scanner behavior.
  `templates.py` defines the printed sheets.
- `tools/`: scripts that regenerate the assets and test photos from the Python app.

## Commands

    ./gradlew :core:test             # compares the Kotlin scanner with Python, tests the routes
    ./gradlew :core:runDesktop       # same server on the Mac: http://localhost:8080/tv
    ./gradlew :app:installDebug      # build and install on the connected Cube
    adb connect CUBE-IP:5555
    adb logcat -s DrawingWall AndroidRuntime chromium

## Things to know

- `Sheets.kt` must match `templates.py`. Add animals only at the end of `KINDS`; marker ids depend on order.
- NanoHTTPD 2.3.1's `parseBody()` crashes on normal photos. `WallServer.firstFile()` replaces it.
- `core` compiles against desktop OpenCV 4.9 and runs on Android OpenCV 4.10. Use APIs found in both.
  Android OpenCV 4.12 crashes when scanning on the Apple silicon TV emulator (SIGILL in `warpPerspective`).
- Release every Mat (use `MatPool`). Scans run one at a time.
- minSdk is 25. `File.renameTo` is used because `java.nio.file` needs API 26.
- There is no login. The server is for a home network only.

## Done

- Tested on a desktop JVM: scanner, storage, server routes, phone page, TV page, help card.
- Checked without a device: the manifest and resources link, and the Activity compiles.
- Opened on an iPhone from the Mac server (`runDesktop`) and looked right. No sheet was scanned;
  that will be done with the APK on the Cube (step 5).

## Still to do

1. Run `./gradlew :core:test`, then `./gradlew :app:assembleDebug`. A full APK has never been built.
2. Check `adb devices`, then the Cube's OS and ABI:
   `adb shell getprop ro.build.version.sdk` and `adb shell getprop ro.product.cpu.abilist`
3. Install, open the app and look for errors in logcat. Confirm the banner shows on the home screen.
4. From the Mac: `curl -F "photo=@core/src/test/resources/bunny.jpg" http://CUBE-IP:8080/api/scan`
   Repeat for all five sheets and `two-corners.jpg`, which should return a friendly 422.
5. Scan a real crayon sheet with an iPhone and an iPad.
6. Measure with 18 drawings. Targets: a scan under 3 seconds and 30 frames per second.
   If animation is slow, first reduce the canvas size, sprite size or fish/bird strip count (`N`) in `tv.html`.
7. Test: the remote's Select button toggles the help card, Home and back, Wi-Fi off and on,
   a restart keeps drawings, and the screen stays on for 15 minutes.

When finished, report the APK path, the install command and anything not tested.
