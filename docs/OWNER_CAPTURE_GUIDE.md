# What to click: capture session on your Infinix phone

Only you do these steps. The script never installs anything, never touches Play, and puts the phone back when it finishes.
Use only fictional sample files. No real documents, no Pro unlock.

## One-time setup
1. On the phone: Settings > About phone > tap "Build number" 7 times. Developer options appears.
2. Settings > Developer options > turn ON "USB debugging".
3. On the laptop, open PowerShell and run once: `pip install pillow`
4. Plug the phone into the laptop with the USB cable. On the phone, a box asks "Allow USB debugging?". Tick "Always allow", tap Allow.

## Check the phone (2 minutes)
5. In PowerShell: `cd C:\Users\Cybium\Desktop\ScanWhirl-App`
6. Run: `python tools/capture.py check`  (this only reads; it changes nothing on the phone)
7. You should see "screen 1080x2460: OK" and "density 480 dpi: OK". If it says NO or STOP, copy the text and send it to me. Do not continue.

## Get and install the test app
I do the building and the download. You only install it.
8. I will tell you: "The APK is in the folder `C:\Users\Cybium\Desktop\ScanWhirl-Reboot\capture-apk`" and the commit it was built from. Open that folder. There are two files: the `.apk` and `BUILD_INFO.txt`. Double-click BUILD_INFO.txt. The line that starts "commit:" must match the one I wrote to you. If it does not match, stop and tell me.
9. Plug the phone in. On the phone, pull down the top bar, tap the "Charging this device via USB" message, and choose "File transfer".
10. On the laptop, in the same folder, right-click the `.apk` file and choose Copy. Open "This PC", then your phone, then "Internal storage", then "Download", and press Ctrl+V.
11. On the phone open the "Files" app, tap "Download", then tap the file that ends in `.apk`, then tap Install. If the phone says it is not allowed to install apps from this source, tap Settings, turn on "Allow from this source", go back, and tap Install.
12. If the phone says it cannot update the app or the install conflicts: Settings > Apps > "ScanWhirl 3 Test" > Uninstall, then repeat step 11. Only this test app is removed. Your real ScanWhirl has a different name and is not touched.
13. It installs next to your real ScanWhirl as "ScanWhirl 3 Test". Do not install another build while a session is running; if you do, the script marks the session INVALID.
## Pick the biggest font
14. Phone: Settings > Display > Font size and style > choose the LARGEST size.
15. In PowerShell run: `adb shell settings get system font_scale` and write down the number (for example 1.3). This is your "max scale".

## Run the session
16. Run (replace the file name and the number): `python tools/capture.py session --milestone M1 --screens tools/screens/M1.json --apk "C:\path\to\file.apk" --max-scale 1.3`
17. The script asks you to set the phone language to English. Do it (Settings > System > Languages), press Enter.
18. For every screen it names, open that screen on the phone, then press Enter in PowerShell. It takes the picture.
19. It repeats at normal font size, then at the biggest font. Then it asks for Hindi and repeats everything.
20. At the end it says "session VALID" or "INVALID" and why. Tell me which one.

## If something goes wrong
21. If the script stops half way: run `python tools/capture.py restore`. That puts the status bar and font size back.
22. Afterwards set your own font size and language again in Settings.