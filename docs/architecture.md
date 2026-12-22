# NexOS architecture notes

## Direction

NexOS is mobile-only, initially targeting AArch64 (ARM64). The intended kernel is custom Rust `no_std`; the user interface and application model will also be native NexOS components, not Android or a Linux distribution.

## First development platform

The initial bring-up target is QEMU's ARM `virt` machine. It provides a stable virtual ARM platform for kernel fundamentals. Early console output uses the virtual PL011 UART at `0x09000000`, and the startup animation uses the QEMU virtual generic timer. These are emulator-specific resources, not universal phone hardware addresses.

## Boot splash

The current prototype is an ANSI-rendered terminal splash over the QEMU serial console: emerald circular indicator spins, settles, then the NexOS wordmark fades in above it. It is intentionally an early visual prototype, not a hardware framebuffer. The next graphics milestone is to initialize a framebuffer in QEMU and port the same animation to a native pixel renderer.

## Physical-device strategy

Every handset needs device-specific boot support and drivers. Before selecting a physical target, NexOS needs a documented boot path and a way to initialize display, touch, storage, timers, interrupts, and power. Modem and camera support are later milestones. No existing Android userspace or Linux kernel is part of the intended NexOS design.

## Milestones

1. ARM64 entry point and serial output in QEMU.
2. Exception vectors, timer interrupts, and memory management.
3. QEMU framebuffer and native boot renderer.
4. Device-tree/platform discovery and a supported development board or handset.
5. Display and touch input on supported hardware.
6. Storage, networking, audio, power management, and application model.

A successful GitHub commit is not the same as a successful build or boot; those still need to be tested.
