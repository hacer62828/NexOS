use core::arch::asm;
use core::ptr::{addr_of, addr_of_mut, read_volatile, write_volatile};

const WIDTH: usize = 640;
const HEIGHT: usize = 480;
const PIXELS: usize = WIDTH * HEIGHT;
const FW_CFG_BASE: usize = 0x0902_0000;
const FW_CFG_DMA: usize = FW_CFG_BASE + 0x10;
const FW_CFG_FILE_DIR: u16 = 0x0019;
const DMA_READ: u32 = 1 << 1;
const DMA_SELECT: u32 = 1 << 3;
const DMA_WRITE: u32 = 1 << 4;
const FOURCC_XRGB8888: u32 = u32::from_le_bytes(*b"XR24");

#[repr(C, align(4096))]
struct Framebuffer([u32; PIXELS]);

#[repr(C)]
struct DmaAccess {
    control: u32,
    length: u32,
    address: u64,
}

#[repr(C)]
struct RamFbConfig {
    address: u64,
    fourcc: u32,
    flags: u32,
    width: u32,
    height: u32,
    stride: u32,
}

static mut FRAMEBUFFER: Framebuffer = Framebuffer([0; PIXELS]);
static mut DMA_ACCESS: DmaAccess = DmaAccess { control: 0, length: 0, address: 0 };
static mut FW_DIRECTORY: [u8; 8192] = [0; 8192];
static mut RAMFB_CONFIG: RamFbConfig = RamFbConfig {
    address: 0, fourcc: 0, flags: 0, width: 0, height: 0, stride: 0,
};

const BLACK: u32 = 0x00070b0a;
const PANEL: u32 = 0x00101816;
const PANEL2: u32 = 0x00151f1b;
const GREEN: u32 = 0x0025d995;
const GREEN_DARK: u32 = 0x00105a42;
const WHITE: u32 = 0x00e9f4ef;
const MUTED: u32 = 0x008da49a;

fn timer_frequency() -> u64 {
    let value: u64;
    unsafe { asm!("mrs {0}, cntfrq_el0", out(reg) value, options(nomem, nostack, preserves_flags)); }
    value
}

fn wait_ms(ms: u64) {
    let frequency = timer_frequency();
    if frequency == 0 { return; }
    let start: u64;
    unsafe { asm!("mrs {0}, cntpct_el0", out(reg) start, options(nomem, nostack, preserves_flags)); }
    let ticks = frequency.saturating_mul(ms) / 1000;
    loop {
        let now: u64;
        unsafe { asm!("mrs {0}, cntpct_el0", out(reg) now, options(nomem, nostack, preserves_flags)); }
        if now.wrapping_sub(start) >= ticks { break; }
        core::hint::spin_loop();
    }
}

fn dma_transfer(selector: u16, control_bits: u32, buffer: *const u8, length: usize) -> bool {
    unsafe {
        let dma = addr_of_mut!(DMA_ACCESS);
        write_volatile(addr_of_mut!((*dma).control), (((selector as u32) << 16) | control_bits).to_be());
        write_volatile(addr_of_mut!((*dma).length), (length as u32).to_be());
        write_volatile(addr_of_mut!((*dma).address), (buffer as u64).to_be());
        write_volatile(FW_CFG_DMA as *mut u64, (dma as u64).to_be());
        let start: u64;
        asm!("mrs {0}, cntpct_el0", out(reg) start, options(nomem, nostack, preserves_flags));
        let timeout = timer_frequency() / 2;
        loop {
            let state = u32::from_be(read_volatile(addr_of!((*dma).control)));
            if state == 0 { return true; }
            if state & 1 != 0 { return false; }
            let now: u64;
            asm!("mrs {0}, cntpct_el0", out(reg) now, options(nomem, nostack, preserves_flags));
            if now.wrapping_sub(start) > timeout { return false; }
            core::hint::spin_loop();
        }
    }
}

fn find_ramfb_selector() -> Option<u16> {
    unsafe {
        let dir = addr_of_mut!(FW_DIRECTORY) as *mut u8;
        if !dma_transfer(FW_CFG_FILE_DIR, DMA_SELECT | DMA_READ, dir, 4) { return None; }
        let count = u32::from_be_bytes([
            read_volatile(dir), read_volatile(dir.add(1)),
            read_volatile(dir.add(2)), read_volatile(dir.add(3)),
        ]) as usize;
        let bytes = 4usize.checked_add(count.checked_mul(64)?)?;
        if bytes > 8192 { return None; }
        if !dma_transfer(FW_CFG_FILE_DIR, DMA_SELECT | DMA_READ, dir, bytes) { return None; }
        let mut i = 0usize;
        while i < count {
            let entry = dir.add(4 + i * 64);
            let select = u16::from_be_bytes([read_volatile(entry.add(4)), read_volatile(entry.add(5))]);
            let mut name = [0u8; 10];
            let mut j = 0;
            while j < 9 { name[j] = read_volatile(entry.add(8 + j)); j += 1; }
            if &name[..9] == b"etc/ramfb" { return Some(select); }
            i += 1;
        }
    }
    None
}

fn init_framebuffer() -> bool {
    let selector = match find_ramfb_selector() { Some(value) => value, None => return false };
    unsafe {
        let fb = addr_of_mut!(FRAMEBUFFER);
        let cfg = addr_of_mut!(RAMFB_CONFIG);
        write_volatile(addr_of_mut!((*cfg).address), (fb as u64).to_be());
        write_volatile(addr_of_mut!((*cfg).fourcc), FOURCC_XRGB8888.to_be());
        write_volatile(addr_of_mut!((*cfg).flags), 0u32.to_be());
        write_volatile(addr_of_mut!((*cfg).width), (WIDTH as u32).to_be());
        write_volatile(addr_of_mut!((*cfg).height), (HEIGHT as u32).to_be());
        write_volatile(addr_of_mut!((*cfg).stride), ((WIDTH * 4) as u32).to_be());
        dma_transfer(selector, DMA_SELECT | DMA_WRITE, cfg as *const u8, 28)
    }
}

fn pixel(x: i32, y: i32, color: u32) {
    if x < 0 || y < 0 || x >= WIDTH as i32 || y >= HEIGHT as i32 { return; }
    unsafe {
        let base = addr_of_mut!(FRAMEBUFFER.0) as *mut u32;
        write_volatile(base.add(y as usize * WIDTH + x as usize), color);
    }
}

fn clear(color: u32) { fill_rect(0, 0, WIDTH as i32, HEIGHT as i32, color); }

fn fill_rect(x: i32, y: i32, w: i32, h: i32, color: u32) {
    let mut yy = y.max(0);
    let bottom = (y + h).min(HEIGHT as i32);
    while yy < bottom {
        let mut xx = x.max(0);
        let right = (x + w).min(WIDTH as i32);
        while xx < right { pixel(xx, yy, color); xx += 1; }
        yy += 1;
    }
}

fn circle(cx: i32, cy: i32, radius: i32, thickness: i32, color: u32) {
    let outer = radius * radius;
    let inner_r = radius - thickness;
    let inner = inner_r * inner_r;
    let mut y = -radius;
    while y <= radius {
        let mut x = -radius;
        while x <= radius {
            let d = x * x + y * y;
            if d <= outer && d >= inner { pixel(cx + x, cy + y, color); }
            x += 1;
        }
        y += 1;
    }
}

fn glyph(c: u8) -> [u8; 7] {
    match c.to_ascii_uppercase() {
        b'A' => [14,17,17,31,17,17,17], b'B' => [30,17,17,30,17,17,30],
        b'C' => [14,17,16,16,16,17,14], b'D' => [30,17,17,17,17,17,30],
        b'E' => [31,16,16,30,16,16,31], b'F' => [31,16,16,30,16,16,16],
        b'G' => [14,17,16,23,17,17,15], b'H' => [17,17,17,31,17,17,17],
        b'I' => [14,4,4,4,4,4,14], b'J' => [7,2,2,2,18,18,12],
        b'K' => [17,18,20,24,20,18,17], b'L' => [16,16,16,16,16,16,31],
        b'M' => [17,27,21,21,17,17,17], b'N' => [17,25,21,19,17,17,17],
        b'O' => [14,17,17,17,17,17,14], b'P' => [30,17,17,30,16,16,16],
        b'Q' => [14,17,17,17,21,18,13], b'R' => [30,17,17,30,20,18,17],
        b'S' => [15,16,16,14,1,1,30], b'T' => [31,4,4,4,4,4,4],
        b'U' => [17,17,17,17,17,17,14], b'V' => [17,17,17,17,17,10,4],
        b'W' => [17,17,17,21,21,21,10], b'X' => [17,17,10,4,10,17,17],
        b'Y' => [17,17,10,4,4,4,4], b'Z' => [31,1,2,4,8,16,31],
        b'0' => [14,17,19,21,25,17,14], b'1' => [4,12,4,4,4,4,14],
        b'2' => [14,17,1,2,4,8,31], b'3' => [30,1,1,14,1,1,30],
        b'4' => [2,6,10,18,31,2,2], b'5' => [31,16,16,30,1,1,30],
        b'6' => [14,16,16,30,17,17,14], b'7' => [31,1,2,4,8,8,8],
        b'8' => [14,17,17,14,17,17,14], b'9' => [14,17,17,15,1,1,14],
        b':' => [0,4,4,0,4,4,0], b'.' => [0,0,0,0,0,12,12],
        b'-' => [0,0,0,31,0,0,0], b' ' => [0;7], _ => [31,17,5,4,0,4,0],
    }
}

fn text(mut x: i32, y: i32, value: &str, scale: i32, color: u32) {
    for ch in value.bytes() {
        let rows = glyph(ch);
        let mut row = 0;
        while row < 7 {
            let mut col = 0;
            while col < 5 {
                if rows[row] & (1 << (4 - col)) != 0 {
                    fill_rect(x + col * scale, y + row as i32 * scale, scale, scale, color);
                }
                col += 1;
            }
            row += 1;
        }
        x += 6 * scale;
    }
}

fn boot_splash() {
    for frame in 0..24 {
        clear(BLACK);
        circle(320, 218, 48, 3, GREEN_DARK);
        let positions = [(320,170),(354,184),(368,218),(354,252),(320,266),(286,252),(272,218),(286,184)];
        let p = positions[frame % positions.len()];
        circle(p.0, p.1, 7, 7, GREEN);
        text(251, 105, "NEXOS", 5, WHITE);
        text(271, 315, "STARTING SYSTEM", 2, MUTED);
        wait_ms(75);
    }
    for level in [1u32,2,3,4,5] {
        clear(BLACK);
        circle(320, 218, 48, 3, GREEN);
        text(251, 105, "NEXOS", 5, 0x00000000 | ((level * 45) << 16) | ((level * 51) << 8) | (level * 48));
        text(271, 315, "STARTING SYSTEM", 2, MUTED);
        wait_ms(65);
    }
}

fn home_screen() {
    clear(BLACK);
    fill_rect(0, 0, 640, 42, PANEL);
    fill_rect(20, 15, 8, 8, GREEN);
    text(38, 13, "NEXOS", 2, WHITE);
    text(548, 15, "ARM64", 1, MUTED);
    text(32, 68, "WELCOME", 3, WHITE);
    text(34, 106, "YOUR SYSTEM IS READY", 1, MUTED);
    fill_rect(24, 145, 592, 118, PANEL);
    fill_rect(24, 145, 4, 118, GREEN);
    text(48, 170, "NEXOS CORE", 2, GREEN);
    text(48, 205, "GRAPHICAL MODE ACTIVE", 1, WHITE);
    text(32, 294, "APPLICATIONS", 2, WHITE);
    let labels = ["FILES", "SETTINGS", "GALLERY", "ABOUT"];
    let xs = [24, 176, 328, 480];
    for i in 0..4 {
        fill_rect(xs[i], 335, 136, 105, PANEL2);
        circle(xs[i] + 68, 367, 13, 3, GREEN);
        text(xs[i] + 31, 400, labels[i], 1, WHITE);
    }
    fill_rect(0, 463, 640, 17, PANEL);
    fill_rect(286, 469, 68, 3, GREEN_DARK);
}

pub fn start() -> bool {
    if !init_framebuffer() { return false; }
    boot_splash();
    home_screen();
    true
}
