# NexOS

**A mobile-first operating system built from the ground up.**

NexOS is an independent operating-system project. It is not Android, does not use the Android framework, and is not a Linux distribution.

## Project direction

- **Platform:** mobile devices only
- **Initial CPU architecture:** AArch64 (ARM64)
- **Kernel:** custom, written in Rust (`no_std`)
- **User interface:** custom dark interface with emerald accents
- **Long-term goal:** boot directly on supported mobile hardware

## Current milestone

The ARM64 QEMU `virt` kernel has a serial-console startup animation: an emerald circular indicator spins, settles, and the NexOS wordmark fades in above it. This is an ANSI terminal prototype, not yet a graphical framebuffer or a phone display.

## Development strategy

Real phones require device-specific boot support, display, touch, storage, power-management, and modem drivers. NexOS is being developed first in an emulator, then graphics and hardware support will be added deliberately. Emulator support does not imply compatibility with any particular phone.

## Repository layout

- `boot/` — early boot code and platform entry points
- `kernel/` — kernel source
- `docs/` — architecture and development notes
- `ui/` — future native NexOS interface
- `drivers/` — future device drivers

## Status

**Early development — not bootable on physical phones.** The QEMU build and boot animation still need a successful test run.

## License

License decision pending.
