# FastCharge

Wired charging speed and live charging info for the Redmi Note 13 4G (sapphire). Written with Jetpack Compose and Material 3 (Material You), in the style of [Wave](https://github.com/ozturkmutlu65/Wave) and Rhythm.

- **Package:** `com.android.fastcharge`
- **Opens from:** Settings → Battery, Settings search, or a long press on the quick settings tile
- **Languages:** English, Turkish

> **Branch `lineage-20`:** APK for the Android 13 ROM (device tree `apps/FastCharge`). It shares the
> system UID, so it only installs in a ROM that signs it with its platform key.

## Features

- **Live info**, once a second while the app is open: power (W), current, voltage, temperature, battery level, charger class, time to full, charge cycles
- **Three modes**, also on the quick settings tile
- Shows when the thermal service has lowered the limit further
- Dark/light theme, dynamic colors, pure black

## Modes

The modes write a level to `/sys/class/power_supply/battery/charge_control_limit`. The kernel looks the level up in the device tree's `thermal-mitigation` table.

| Mode | Level | Battery current |
|---|---|---|
| Slow | 12 | up to 1 A |
| Fast | 9 | up to 2.5 A |
| Super Fast | 0 | no cap |

The saved mode is applied again after a restart, when the charger is plugged in and when the screen turns on, but only if the kernel allows more current than the mode does. A stricter level set by the thermal service is left alone.

## In the ROM

```bash
git clone https://github.com/ozturkmutlu65/packages_apps_FastCharge -b cnb packages/apps/FastCharge
```

```makefile
# device.mk
$(call inherit-product, packages/apps/FastCharge/fastcharge.mk)
```

`app/Android.bp` builds the app from source with the platform key. It also adds `android:sharedUserId="android.uid.system"` to the manifest, which is how the app may write the node. All libraries come from AOSP.

To build only the app: `mka FastCharge`

## KernelSU module

Installs the app without building the ROM. The APK isn't signed with the platform key, so the module loads SELinux rules (`ksu/sepolicy.rule`) and opens the node to the app after boot (`ksu/service.sh`).

```sh
# Termux; the same keystore as Wave and Rhythm
pkg install zip
cp ~/Wave/keystore.properties ~/Wave/*.jks ~/Wave/local.properties ~/packages_apps_FastCharge/
cd ~/packages_apps_FastCharge && ./gradlew assembleRelease && ./ksu/build.sh
```

Install `FastCharge-KernelSU.zip` in the KernelSU manager and restart. On install the module clears Android's package cache; without that Android keeps showing the ROM's FastCharge, whose file has the same path and date. GitHub Actions builds the same files; add the `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` secrets, or every build is signed with a different debug key.

The app is persistent, so Android refuses to update it as a plain APK. Update the module instead.

## Troubleshooting

```sh
logcat -s FastCharge
logcat | grep avc | grep battery_supply
su -c 'ls -lZ /sys/class/power_supply/battery/charge_control_limit'
```

## Credits

- kenway214: FastCharge for Poco F6 (peridot)
- ozturkmutlu65: sapphire port, version 3
- [YAAP FastCharge](https://github.com/yaap/packages_apps_FastCharge): original concept

Apache License 2.0
