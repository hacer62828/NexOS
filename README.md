# NexOS

**A mobile-first operating system built from the ground up.**

NexOS is an independent OS project. It is not Android and is not a Linux distribution.

## Project direction

- Mobile-only project
- Initial CPU architecture: AArch64 (ARM64)
- Custom Rust `no_std` kernel
- Native dark interface with emerald accents
- Long-term goal: boot directly on supported mobile hardware

## Current milestone

The ARM64 QEMU `virt` build now includes a native 640x480 XRGB8888 framebuffer renderer using QEMU ramfb. The kernel draws an animated graphical boot splash and a first home-screen mockup directly into guest memory. UART output remains available for diagnostics.

## Run

Install Rust and QEMU with AArch64 system emulation, then run:

```sh
./scripts/run-qemu.sh
```

This opens a QEMU graphical window on supported desktop systems. Set `NEXOS_HEADLESS=1` for serial-only CI.

## Status

Early experimental development. The graphical home screen is a static first mockup; touch input, real apps, persistent storage, and physical-device drivers are not implemented. This is not a flashable phone image.
