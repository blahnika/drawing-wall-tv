# Drawing Wall TV

Color a sheet, photograph it with a phone or tablet, and watch it come alive on a Fire TV Stick
or Cube. The Fire TV does all the work: no computer, cloud or internet is needed once the app is installed.

## How to use it

1. **Print the sheets.** Use `drawing-wall/coloring-sheets.pdf`, or tap **Print coloring sheets** on
   the phone page. There is a bunny, penguin, dino, bird and fish.
2. **Color one.** Write a name in the name box and it floats above the animal on the TV.
3. **Open Drawing Wall on the TV.** Leave it open while people are scanning.
4. **Point an iPhone or iPad camera at the QR code on the TV** and tap the link. The phone must be on
   the same Wi-Fi as the TV.
5. **Tap Scan a drawing** and photograph the whole page, with all four corner squares showing.
6. **Look at the TV.** The drawing appears in a few seconds, then joins the others.

## Change the background

On the phone page, tap a picture under **Background on the TV**: Snowy forest, Flower meadow, Sunny
beach, Dino valley, Under the sea or Outer space. The TV changes within a few seconds and remembers the
choice. The animals stay. The colors drift slowly while
it runs, and four of the scenes go from day to night and back every 8 minutes.

## Good to know

- Only the printed sheets work. Plain paper won't scan.
- If a photo doesn't work, the phone says why. Lay the page flat in good light and try again.
- Several phones can be used. Scans are handled one at a time.
- The remote's Select button hides or shows the QR code.
- The TV shows the newest 18 drawings and keeps the newest 200, even after a restart.
- To remove a drawing, tap **Remove** under it on the phone page. This can't be undone, and anyone
  on the phone page can do it.
- If the TV says "No network", reconnect the Fire TV to Wi-Fi.
- There is no login. Keep it on your home network.

## Install it on a Fire TV

Works on a Fire TV Stick 4K Max with Fire OS 8 and a Fire TV Cube with Fire OS 7. Each TV has its own
QR code and drawings. It needs an Android-based Fire OS and won't install on
Vega OS.

### On the TV, with no computer

1. Install the free **Downloader** app from the Amazon Appstore.
2. Turn on **Install unknown apps** for Downloader in the developer options. If they're missing, press
   Select seven times on the device name under About.
3. In Downloader, enter this link, then install:

       https://github.com/blahnika/drawing-wall-tv/releases/latest/download/drawing-wall-tv.apk

To update, do step 3 again. Saved drawings are kept. If the TV has a copy you built yourself, uninstall
it first, which removes its drawings.

### From a Mac, to build it yourself

1. On the TV, turn on ADB debugging in the developer options. If they're missing, press Select seven
   times on the device name under About.
2. Find the TV's IP address under About > Network.
3. On the Mac, in this folder:

       adb connect FIRE-TV-IP:5555
       ./gradlew :app:installDebug

4. Accept the prompt on the TV. If the first try says "failed to authenticate", connect again.
   "Unauthorized" means the prompt is still waiting on the TV.

If `adb` isn't found, use `~/Library/Android/sdk/platform-tools/adb`. Close any running emulator
first, because `installDebug` installs on every connected device.

For development, testing and technical notes, see [INSTRUCTIONS.md](INSTRUCTIONS.md).
