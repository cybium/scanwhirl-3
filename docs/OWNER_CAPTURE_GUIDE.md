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
6. Run: `python tools/capture.py check`
7. You should see "screen 1080x2460: OK". If it says NO or STOP, copy the text and send it to me. Do not continue.

## Install the test app (your step, not mine)
8. I will give you one APK file name. Install it either by copying it to the phone and tapping it, or with `adb install -r "C:\path\to\file.apk"`.
9. It installs next to your real ScanWhirl, as "ScanWhirl 3 Test". Your real app is not changed.
10. Do not install another build while a session is running. If you do, the script marks the session INVALID.

## Pick the biggest font
11. Phone: Settings > Display > Font size and style > choose the LARGEST size.
12. In PowerShell run: `adb shell settings get system font_scale` and write down the number (for example 1.3). This is your "max scale".

## Run the session
13. Run (replace the file name and the number): `python tools/capture.py session --milestone M1 --screens tools/screens/M1.json --apk "C:\path\to\file.apk" --max-scale 1.3`
14. The script asks you to set the phone language to English. Do it (Settings > System > Languages), press Enter.
15. For every screen it names, open that screen on the phone, then press Enter in PowerShell. It takes the picture.
16. It repeats at normal font size, then at the biggest font. Then it asks for Hindi and repeats everything.
17. At the end it says "session VALID" or "INVALID" and why. Tell me which one.

## If something goes wrong
18. If the script stops half way: run `python tools/capture.py restore`. That puts the status bar and font size back.
19. Afterwards set your own font size and language again in Settings.