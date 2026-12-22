#![no_std]
#![no_main]

use core::panic::PanicInfo;
use core::arch::global_asm;

global_asm!(include_str!("../../boot/aarch64/entry.S"));
use core::ptr::write_volatile;

const PL011_UART_BASE: usize = 0x0900_0000;
const UART_DR: usize = PL011_UART_BASE;

/// Minimal QEMU ARM virt-machine serial output.
/// This is an emulator bring-up aid, not a phone UART driver.
fn uart_write_byte(byte: u8) {
    unsafe { write_volatile(UART_DR as *mut u8, byte); }
}

fn uart_write(message: &str) {
    for byte in message.bytes() {
        if byte == b'\n' { uart_write_byte(b'\r'); }
        uart_write_byte(byte);
    }
}

#[no_mangle]
pub extern "C" fn rust_main() -> ! {
    uart_write("\nNexOS kernel booted.\n");
    uart_write("ARM64 bring-up environment: QEMU virt.\n");
    uart_write("This is an early kernel milestone, not a phone-ready OS.\n");
    loop { core::hint::spin_loop(); }
}

#[panic_handler]
fn panic(_info: &PanicInfo) -> ! {
    uart_write("\nNexOS kernel panic.\n");
    loop { core::hint::spin_loop(); }
}
