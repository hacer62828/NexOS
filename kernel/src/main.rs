#![no_std]
#![no_main]

use core::arch::global_asm;
use core::panic::PanicInfo;
use core::ptr::write_volatile;

mod boot_splash;

global_asm!(include_str!("../../boot/aarch64/entry.S"));

// QEMU `virt` machine PL011 UART. These addresses are emulator-specific.
const UART_BASE: usize = 0x0900_0000;
const UART_DR: usize = UART_BASE;
const UART_FR: usize = UART_BASE + 0x18;
const UART_IBRD: usize = UART_BASE + 0x24;
const UART_FBRD: usize = UART_BASE + 0x28;
const UART_LCR_H: usize = UART_BASE + 0x2c;
const UART_CR: usize = UART_BASE + 0x30;

unsafe fn mmio_write(address: usize, value: u32) {
    write_volatile(address as *mut u32, value);
}

fn uart_init() {
    unsafe {
        mmio_write(UART_CR, 0);
        mmio_write(UART_IBRD, 13);
        mmio_write(UART_FBRD, 1);
        mmio_write(UART_LCR_H, (1 << 4) | (3 << 5));
        mmio_write(UART_CR, (1 << 0) | (1 << 8) | (1 << 9));
    }
}

pub fn uart_write_byte(byte: u8) {
    unsafe {
        while read_uart_flags() & (1 << 5) != 0 {
            core::hint::spin_loop();
        }
        write_volatile(UART_DR as *mut u32, byte as u32);
    }
}

fn read_uart_flags() -> u32 {
    unsafe { core::ptr::read_volatile(UART_FR as *const u32) }
}

pub fn uart_write(message: &str) {
    for byte in message.bytes() {
        if byte == b'\n' { uart_write_byte(b'\r'); }
        uart_write_byte(byte);
    }
}

#[no_mangle]
pub extern "C" fn rust_main() -> ! {
    uart_init();
    boot_splash::show();
    uart_write("\nNexOS kernel online.\n");
    uart_write("Platform: QEMU ARM64 virt machine.\n");
    uart_write("Console: QEMU PL011 serial output.\n");
    uart_write("Graphics framebuffer: not implemented yet.\n");
    uart_write("NexOS is experimental and is not ready for physical phones.\n");
    loop { core::hint::spin_loop(); }
}

#[panic_handler]
fn panic(_info: &PanicInfo) -> ! {
    uart_write("\nNexOS kernel panic.\n");
    loop { core::hint::spin_loop(); }
}
