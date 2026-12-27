# Drawing Wall TV

Color a sheet, photograph it with a phone or tablet, and watch it come alive on a Fire TV Cube.

1. Print `drawing-wall/coloring-sheets.pdf`.
2. Turn on ADB debugging in the Cube's developer options, then on the Mac:

       adb connect CUBE-IP:5555
       ./gradlew :app:installDebug

3. Open **Drawing Wall** on the Cube and point an iPhone or iPad camera at the QR code on the TV.
   Both must be on the same Wi-Fi.

The remote's Select button hides or shows the QR card. Remove drawings from the phone page.

To try it without a Cube, run `./gradlew :core:runDesktop` and open http://localhost:8080/tv.

Remaining work is in [INSTRUCTIONS.md](INSTRUCTIONS.md).
