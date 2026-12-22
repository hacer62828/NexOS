.section .text.boot
.global _start
.type _start, %function
_start:
    // QEMU virt enters at the kernel image entry point in EL1/EL2.
    // Establish a private stack before entering Rust.
    ldr x0, =__stack_top
    mov sp, x0
    bl rust_main
1:
    wfe
    b 1b
.size _start, . - _start

.section .bss.stack, "aw", %nobits
.align 12
.global __stack_bottom
__stack_bottom:
    .skip 65536
.global __stack_top
__stack_top:
