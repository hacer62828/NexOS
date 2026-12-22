# NexOS architecture notes

## Direction

NexOS is a mobile-only independent OS project, initially targeting AArch64. Its kernel is custom Rust `no_std`; the UI is rendered by NexOS itself rather than an Android or Linux userspace.

## QEMU graphical platform

The development target is QEMU ARM `virt`. Early UART output uses the virtual PL011 at `0x09000000`. Graphics use QEMU's `ramfb` device, configured through the fw_cfg DMA interface. The first renderer is a small pixel/bitmap-font renderer at 640x480 XRGB8888.

The fw_cfg MMIO base used by this first bring-up driver is QEMU ARM virt's current default mapping. A future platform layer must discover it from the device tree rather than assume this address on other machines.

## Current graphical milestone

The kernel configures the ramfb framebuffer, animates an emerald circular boot indicator and NexOS wordmark, then draws a dark home screen with a status bar, system card, and application tiles. The screen is currently a static mockup after boot; it is not yet a full touch-driven desktop.

## Physical-device strategy

Every handset needs device-specific boot support and drivers. NexOS still needs exception vectors, robust memory management, device-tree discovery, display/touch support, storage, interrupts, power management, and a documented boot chain before any physical handset could be considered. This QEMU build is not compatible with the ZTE Blade A54.

## Milestones

1. ARM64 entry point and serial output in QEMU.
2. QEMU ramfb framebuffer and native pixel renderer (in progress).
3. Exception vectors, timer interrupts, and memory management.
4. Touch input and UI event model.
5. Storage, networking, audio, power management, and application model.
6. Device-specific porting after a supported handset is selected.
