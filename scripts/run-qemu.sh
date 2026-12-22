#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

command -v cargo >/dev/null || { echo "Install Rust and Cargo first." >&2; exit 1; }
command -v qemu-system-aarch64 >/dev/null || { echo "Install QEMU with the AArch64 system emulator." >&2; exit 1; }

rustup target add aarch64-unknown-none
cargo build -p nexos-kernel --target aarch64-unknown-none

DISPLAY_ARGS=(-display gtk)
if [[ "${NEXOS_HEADLESS:-0}" == "1" ]]; then
  DISPLAY_ARGS=(-display none)
fi

qemu-system-aarch64 \
  -machine virt \
  -cpu cortex-a57 \
  -m 256M \
  -device ramfb \
  "${DISPLAY_ARGS[@]}" \
  -serial mon:stdio \
  -kernel target/aarch64-unknown-none/debug/nexos-kernel
