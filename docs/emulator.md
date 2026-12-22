# NexOS emulator bring-up

The first target is QEMU's ARM `virt` machine. This is a serial-console bring-up environment, not a graphical phone emulator.

## Run

Install Rust with rustup, add the `aarch64-unknown-none` target, and install QEMU with the AArch64 system emulator. From the repository root:

```sh
chmod +x scripts/run-qemu.sh
./scripts/run-qemu.sh
```

The boot splash uses ANSI terminal control sequences over QEMU's virtual PL011 UART. It clears the terminal, animates an emerald circular indicator, lets it settle, and fades in the NexOS wordmark above it. A terminal that supports ANSI 24-bit color will show the intended black-and-emerald look.

This is an early visual prototype: it is not a pixel framebuffer, touch interface, or physical-device display driver. The next graphics milestone is a QEMU framebuffer and a native renderer so the same animation can be drawn directly to a screen.

## Safety and compatibility

The UART address and timer-based animation are specific to the QEMU ARM `virt` development platform. They are not ZTE Blade A54 hardware support. Do not treat this build as ready to replace MyOS or boot on a physical phone.

The repository also includes a GitHub Actions workflow (`.github/workflows/qemu.yml`) that builds the ARM64 kernel and checks that the QEMU serial output reaches the kernel-online message on pushes and pull requests.
