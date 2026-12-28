# Instructions: the Drawing Wall TV app

A standalone Fire TV Stick app. Kids color a printed sheet, an iPhone or iPad on the same Wi-Fi
photographs it in Safari, and the drawing comes alive on the TV. No Mac, cloud or internet is
needed at runtime. Sideloaded, never published.

## Layout

- `app/`: Android only. One full-screen Activity starts the server and shows `/tv` in a WebView.
- `core/`: plain Kotlin, no Android imports. Scanner (OpenCV), storage and web server, tested on the Mac.
- `app/src/main/assets/www/`: the TV page and phone page. `tv.html` stays old-style JavaScript (ES5),
  because a TV's WebView may be old. `scenes.js` draws the backgrounds for both pages, so it is ES5 too.
- `drawing-wall/`: the original Python app and the reference for scanner behavior.
  `templates.py` defines the printed sheets.
- `tools/`: scripts that regenerate the assets and test photos from the Python app.

## Commands

    ./gradlew :core:test             # compares the Kotlin scanner with Python, tests the routes
    ./gradlew :core:runDesktop       # same server on the Mac: http://localhost:8080/tv
    ./gradlew :app:installDebug      # build and install on the connected Fire TV
    adb connect FIRE-TV-IP:5555
    adb logcat -s DrawingWall AndroidRuntime chromium

## Run it without a Fire TV

**On the Mac:** run `./gradlew :core:runDesktop` and open http://localhost:8080/tv. To scan with a phone
on the same Wi-Fi, open `http://MAC-IP:8080`. The QR code points to `localhost`, so phones can't use it.

**On an Android TV emulator:** create a TV device with an arm64-v8a image (Apple silicon Macs only) and
run the app. Phones can't reach the emulator, so send it a test photo from the Mac:

    adb forward tcp:18080 tcp:8080
    curl -F "photo=@core/src/test/resources/bunny.jpg" http://localhost:18080/api/scan

## Things to know

- `Sheets.kt` must match `templates.py`. Add animals only at the end of `KINDS`; marker ids depend on order.
- NanoHTTPD 2.3.1's `parseBody()` crashes on normal photos. `WallServer.firstFile()` replaces it.
- `core` compiles against desktop OpenCV 4.9 and runs on Android OpenCV 4.11. Use APIs found in both.
  Android OpenCV 4.12, 4.13 and 4.14 crash on the Apple silicon TV emulator (SIGILL).
- `app/src/main/jniLibs` holds the arm64 `libc++_shared.so` from OpenCV 4.12, because the one in 4.11 doesn't
  support devices with 16 KB memory pages. Remove it when OpenCV is upgraded.
- To add a background, add an entry to `SCENES` in `scenes.js`. The phone button appears by itself.
  Keep the sky, ground and water in the same places so the animals fit.
- Release every Mat (use `MatPool`). Scans run one at a time.
- minSdk is 25. `File.renameTo` is used because `java.nio.file` needs API 26.
- There is no login. The server is for a home network only.

## Done

- Tested on a desktop JVM: scanner, storage, server routes, phone page, TV page, help card.
- Tested on an Android TV emulator (API 36): install, scans, remote, restart.
- Opened on an iPhone from the Mac server (`runDesktop`) and looked right.
- Tested on December 27, 2026 on a Fire TV Stick 4K Max (`AFTKRT`, Fire OS 8.1.8.6, API 30, 32-bit ARM):
  - Two kids' crayon sheets, a penguin and a bird, scanned with a phone and came alive with their names.
  - All five test photos scan. `two-corners.jpg` returns the friendly 422.
  - Test photos take 1.4 to 2.2 seconds. A 12-megapixel photo takes 3.3 to 3.8 seconds, about 1.2 of
    it sending over Wi-Fi. That is just over the 3-second target.
  - About 60 frames per second with 18 drawings. The target was 30.
  - Select toggles the help card. Home, Back, quick reopening and restarting work, and drawings are kept.
  - The screen stayed on for over 15 minutes with no remote input.
- Backgrounds: all six switch from the phone page in Chrome on the Mac.
- Tested on December 28, 2026 on a Fire TV Cube (`AFTGAZL`, Fire OS 7.7.1.8, API 28, 32-bit ARM) with OpenCV 4.11:
  - All five test photos scan, in 0.7 to 1.6 seconds. `two-corners.jpg` returns the friendly 422.
  - All six backgrounds run at about 60 frames per second with 5 drawings.
- Tested the same version on December 28, 2026 on the Fire TV Stick 4K Max:
  - Updating kept all 9 saved drawings.
  - All five test photos scan, in 1.5 to 2.7 seconds.
  - All six backgrounds run at about 60 frames per second with 9 drawings.

## Still to check

1. The app and its banner show in the Fire TV's app list.
2. The wall recovers after turning Wi-Fi off and on.
3. Real sheets scan from both an iPhone and an iPad.

If animation ever gets slow, first reduce the canvas size, sprite size or fish/bird strip count (`N`)
in `tv.html`.
