# Drawing Wall TV

Color a sheet, photograph it with a phone or tablet, and watch it come alive on a Fire TV Cube.
The Cube does all the work: no computer, cloud or internet is needed once the app is installed.

**Status:** works on an Android TV emulator (API 36). The phone page opens and looks right on an iPhone.
Not yet tested: a real Cube, or scanning a real sheet with a phone.

## Set it up on the Cube

1. Print `drawing-wall/coloring-sheets.pdf`.
2. Turn on ADB debugging in the Cube's developer options, then on the Mac:

       adb connect CUBE-IP:5555
       ./gradlew :app:installDebug

   If `adb` isn't found, use `~/Library/Android/sdk/platform-tools/adb`. Close any running
   emulator first, because `installDebug` installs on every connected device.
3. Open **Drawing Wall** on the Cube and point an iPhone or iPad camera at the QR code on the TV.
   Both must be on the same Wi-Fi.

## Use it

- Get all four corner squares in the photo.
- The remote's Select button hides or shows the QR card.
- The TV shows the newest 18 drawings. The Cube keeps the newest 200, even after a restart.
- Remove drawings from the phone page. It can also print more sheets.
- Phones can only connect while the app is running.
- There is no login. Keep it on your home network.

## Try it without a Cube

**On the Mac:** run `./gradlew :core:runDesktop` and open http://localhost:8080/tv.
To scan with a phone on the same Wi-Fi, open `http://MAC-IP:8080`.

**On an Android TV emulator:** in Android Studio's Device Manager, create a TV device with an
arm64-v8a image (Apple silicon Macs only), then run the app. Phones can't reach the emulator, so
send it a test photo from the Mac:

    adb forward tcp:18080 tcp:8080
    curl -F "photo=@core/src/test/resources/bunny.jpg" http://localhost:18080/api/scan

## Development

    ./gradlew :core:test             # scanner and server tests
    ./gradlew :app:assembleDebug     # app/build/outputs/apk/debug/app-debug.apk

Project layout, technical notes and remaining work are in [INSTRUCTIONS.md](INSTRUCTIONS.md).
