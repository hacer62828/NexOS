# NexOS architecture notes

## Why ARM64 first?

Modern phones and tablets overwhelmingly use 64-bit ARM processors. ARM64 is therefore the first CPU architecture for NexOS. This does not imply support for every ARM64 phone: boot chains and peripherals vary by device.

## First development platform

The initial bring-up target is QEMU's ARM `virt` machine. It provides a stable virtual ARM platform so kernel fundamentals can be developed without depending on a particular handset. The early serial console uses the virtual PL011 UART at `0x09000000`; this address is specific to the QEMU `virt` platform and must not be treated as a universal phone hardware address.

## Physical-device strategy

Before selecting a real handset, the project must identify a device with a documented boot process and a viable path to initialize its display, touch controller, storage, timers, interrupts, and power management. Modem and camera support are separate, later milestones. No existing Android userspace or Linux kernel is part of the intended NexOS design.

## Milestones

1. ARM64 entry point and serial output in QEMU.
2. Exception vectors, timer interrupts, and memory management.
3. Device-tree/platform discovery and a first supported development board or handset.
4. Display and touch input.
5. A native compositor and glass-style shell.
6. Storage, networking, audio, power management, and application model.

The repository is currently at the initial scaffold stage. A successful GitHub commit is not the same as a successful build or boot; those still need to be tested.
