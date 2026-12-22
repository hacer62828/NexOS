# NexOS

**A mobile-first operating system built from the ground up.**

NexOS is an independent operating-system project. It is not Android, does not use the Android framework, and is not a Linux distribution.

## Project direction

- **Platform:** mobile devices only
- **Initial CPU architecture:** AArch64 (ARM64)
- **Kernel:** custom, written in Rust (`no_std`)
- **User interface:** custom dark glass interface with emerald accents
- **Long-term goal:** boot directly on supported mobile hardware

## Development strategy

Real phones require device-specific boot support, display, touch, storage, power-management, and modem drivers. NexOS will first establish a small ARM64 kernel and a repeatable emulator-based development target, then add hardware support deliberately. The emulator target is not a claim of compatibility with any particular phone.

## Repository layout

- `boot/` — early boot code and platform entry points
- `kernel/` — kernel source
- `docs/` — architecture and development notes
- `ui/` — future native NexOS interface
- `drivers/` — future device drivers

## Status

**Early development — not yet bootable on physical phones.**

The first milestone is a minimal ARM64 kernel that can be built and tested in an emulator.

## License

License decision pending.
