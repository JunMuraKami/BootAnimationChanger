# BootAnimationChanger

[日本語](README.ja.md)

A root module with a companion app that changes the boot animation on custom ROMs. Pick a file in the app, reboot, and it is shown at boot. System files are not modified: the selected file is bind-mounted over the stock one, so removing the module brings the stock animation back.

## Supported files

- `bootanimation` / `bootanimation.zip`: imported as is
- `.mtz` (Xiaomi/HyperOS theme): the `bootanimation` inside is extracted

No animations are included. Use files you have the right to use.

## Requirements

- Android 10 or later
- Magisk 20.4+ or KernelSU (KernelSU needs a metamodule that mounts `system`, such as Hybrid Mount)
- A stock boot animation in one of these places:
  - `/product/media/bootanimation.zip`
  - `/system/media/bootanimation.zip`
  - `/oem/media/bootanimation.zip`
  - `/my_product/media/bootanimation/bootanimation.zip` (ColorOS-based ROMs)

## Install

1. Install the module zip in your root manager and reboot. The app appears automatically.
2. Allow root access for BootAnimationChanger in your superuser app. Magisk 31+ shows no prompt, and KernelSU may hide it until system apps are shown.
3. Open the app, choose a file, and tap **Use this**.

To go back, tap **Use stock** or remove the module. Removing the module also removes the app.

## Good to know

- The app is added as a system app by the module, so **it does not go through Google Play Protect's install-time check**. The full source is in this repository.
- Because it is a system app, it also appears in work profiles.
- The app uses root only to apply, restore and test the animation and to reboot.
- On ColorOS-based ROMs, the first line of `desc.txt` is rewritten when applied so that the position and speed are correct. The imported file is not changed.

## Tested

| ROM | Root | Version |
|---|---|---|
| LineageOS 23.2 (Android 16) | Magisk alpha 31 | v1.9 |
| ColorOS 16 port (Android 16) | KernelSU Next + Hybrid Mount | v1.9 |
| EuclidOS v3.2 (Android 16) | Magisk 30.6 | v1.8 |

Not tested: APatch, official KernelSU, Android 15 and earlier, installing from recovery, and `trim.txt` animations on ColorOS. If your device does not boot normally, disable the module from safe mode or recovery.

## Build

Windows, Python 3, Android SDK (build-tools 31.0.0, platform 31) and the JDK bundled with Android Studio. The paths are at the top of `build/build.py`.

Write a password of your choice in `build/key.pass`, then run:

```
python build/build.py
```

A signing key is created on the first build. Neither file is in this repository.

## Authors

JunMuraKami and Claude Opus 5.6 (Anthropic)

## License

[MIT](LICENSE)
