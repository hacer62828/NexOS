# Running NexOS in the ARM64 emulator

## Requirements

- Rust toolchain with Cargo
- Rust target `aarch64-unknown-none`
- QEMU AArch64 system emulator (`qemu-system-aarch64`)

## Run

From the repository root:

```sh
chmod +x scripts/run-qemu.sh
./scripts/run-qemu.sh
```

The initial kernel milestone reports boot messages through the QEMU `virt` machine PL011 serial console. Exit QEMU with `Ctrl-A`, then `X` when using the standard `-nographic` console.

This is a text-console bring-up test, not the graphical mobile interface. The PL011 address and QEMU machine configuration are emulator-specific and are not phone hardware support.

If the kernel does not boot with the installed QEMU version, capture the complete build output and emulator output before changing the boot configuration.
