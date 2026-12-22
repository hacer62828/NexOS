use core::arch::asm;

const ESC: &str = "\x1b[";

fn wait_ms(milliseconds: u64) {
    let frequency: u64;
    unsafe { asm!("mrs {0}, cntfrq_el0", out(reg) frequency, options(nomem, nostack, preserves_flags)); }
    if frequency == 0 { return; }
    let ticks = frequency.saturating_mul(milliseconds) / 1000;
    let start: u64;
    unsafe { asm!("mrs {0}, cntpct_el0", out(reg) start, options(nomem, nostack, preserves_flags)); }
    loop {
        let now: u64;
        unsafe { asm!("mrs {0}, cntpct_el0", out(reg) now, options(nomem, nostack, preserves_flags)); }
        if now.wrapping_sub(start) >= ticks { break; }
        core::hint::spin_loop();
    }
}

fn frame(lines: [&str; 7]) {
    super::uart_write("\x1b[H");
    super::uart_write("\x1b[38;2;35;210;135m");
    for line in lines {
        super::uart_write("                    ");
        super::uart_write(line);
        super::uart_write("\n");
    }
}

pub fn show() {
    // Clear the terminal and keep the splash centered on a standard 80x24 console.
    super::uart_write("\x1b[2J\x1b[?25l\x1b[H\x1b[40m");
    super::uart_write("\x1b[2;37;40m\n\n\n\n\n\n\n\n");
    super::uart_write("\x1b[0m");

    let frames: [[&str; 7]; 8] = [
        ["       .---*---.", "     .'         '.", "    /             \\", "   |               |", "    \\             /", "     '.         .'", "       '-------'"],
        ["       .-------.", "     .'         '*", "    /             \\", "   |               |", "    \\             /", "     '.         .'", "       '-------'"],
        ["       .-------.", "     .'         '.", "    /             *", "   |               |", "    \\             /", "     '.         .'", "       '-------'"],
        ["       .-------.", "     .'         '.", "    /             \\", "   |               |", "    \\             *", "     '.         .'", "       '-------'"],
        ["       .-------.", "     .'         '.", "    /             \\", "   |               |", "    \\             /", "     '.         .'", "       '---*---'"],
        ["       .-------.", "     .'         '.", "    /             \\", "   |               |", "    *             /", "     '.         .'", "       '-------'"],
        ["       .-------.", "     .'         '.", "    *             \\", "   |               |", "    \\             /", "     '.         .'", "       '-------'"],
        ["       .-------.", "     *'         '.", "    /             \\", "   |               |", "    \\             /", "     '.         .'", "       '-------'"],
    ];

    for _ in 0..3 {
        for f in &frames {
            frame(*f);
            wait_ms(95);
        }
    }

    // Let the ring settle, then fade the wordmark in above it.
    frame(frames[0]);
    wait_ms(250);
    super::uart_write("\x1b[9;31H");
    for level in [35, 65, 95, 125, 155, 185, 215, 245] {
        super::uart_write("\x1b[38;2;");
        write_number(level);
        super::uart_write(";255;");
        write_number(level);
        super::uart_write("m          NexOS          ");
        wait_ms(85);
        super::uart_write("\x1b[9;31H");
    }
    super::uart_write("\x1b[0m\x1b[?25h\n");
    wait_ms(350);
}

fn write_number(mut value: u16) {
    let mut digits = [0u8; 3];
    let mut i = 3;
    if value == 0 {
        super::uart_write("0");
        return;
    }
    while value > 0 && i > 0 {
        i -= 1;
        digits[i] = b'0' + (value % 10) as u8;
        value /= 10;
    }
    for digit in &digits[i..] {
        super::uart_write_byte(*digit);
    }
}
