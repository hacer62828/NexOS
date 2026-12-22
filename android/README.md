# NexOS Android launcher

This is the Android host app for running the NexOS ARM64 kernel in QEMU. It is a virtual-machine app; it does not replace Android or flash the phone.

## Build status

The Android project is being brought online in stages. The QEMU engine must be built for Android arm64-v8a before the app can boot the guest. The desktop QEMU binary and Linux-host kernel artifact are not Android-compatible.

The Android engine workflow builds QEMU's AArch64 system emulator for Android. It is a prerequisite, not itself an APK.

## Requirements

- Android Studio with Android SDK 35
- JDK 17
- Android arm64-v8a device (the host app targets ARM64)

Open this directory in Android Studio after the Gradle project is complete.
