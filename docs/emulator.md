# NexOS emulator bring-up

The first graphical target is QEMU's ARM `virt` machine with the `ramfb` display device.

## Run the graphical emulator

Install Rust with rustup and QEMU with the AArch64 system emulator. On a desktop Linux system, run:

```sh
chmod +x scripts/run-qemu.sh
./scripts/run-qemu.sh
```

QEMU opens a graphical window. The custom Rust kernel discovers the `etc/ramfb` fw_cfg entry, configures a 640x480 XRGB8888 framebuffer using the fw_cfg DMA interface, draws an animated NexOS boot splash, and then renders the first home-screen mockup directly into guest framebuffer memory.

For a headless serial-only CI run:

```sh
NEXOS_HEADLESS=1 ./scripts/run-qemu.sh
```

The framebuffer uses QEMU's ARM `virt` fw_cfg MMIO location and ramfb device. This is a development-platform driver, not a generic physical-phone display driver. The UI is currently static after the splash: touch input, real applications, storage, and window management are not implemented yet.

## Android app status

A standalone Android emulator app needs an Android-native QEMU engine (or another supported virtualization backend) packaged with the app. The current kernel artifact alone is not an APK and cannot launch itself outside an emulator. Android packaging is a separate deliverable after the graphical guest has been validated.

## Safety and compatibility

This build is for QEMU only. It is not a flashable ZTE Blade A54 image and must not be used to replace MyOS.
