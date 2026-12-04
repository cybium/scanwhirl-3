#!/usr/bin/env python3
"""gate/ci_avd.py - LEAD-OWNED. Runs on the CI runner after the emulator image is created and before it starts (pre-emulator-launch-script).
Makes the virtual phone the owner's phone: 1080x2460 pixels at 480 dpi (360 x 820 dp). Whatever happens here, gate/device_check.py
measures the emulator afterwards and FAILS the job if it is not that screen, so a silent failure of this script cannot hide.
"""
import glob
import os

SET = {"hw.lcd.width": "1080", "hw.lcd.height": "2460", "hw.lcd.density": "480", "skin.name": "1080x2460", "skin.path": "1080x2460"}


def main():
    found = glob.glob(os.path.expanduser("~/.android/avd/*.avd/config.ini"))
    if not found:
        print("ci_avd: no AVD config.ini found (the device check will report the real screen)")
        return
    for path in found:
        lines = open(path, encoding="utf-8").read().splitlines()
        seen = set()
        out = []
        for line in lines:
            key = line.split("=", 1)[0].strip()
            if key in SET:
                out.append(f"{key}={SET[key]}")
                seen.add(key)
            else:
                out.append(line)
        out += [f"{k}={v}" for k, v in SET.items() if k not in seen]
        open(path, "w", encoding="utf-8").write("\n".join(out) + "\n")
        print(f"ci_avd: {path} set to 1080x2460 at 480 dpi")


if __name__ == "__main__":
    main()