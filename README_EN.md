# CoreXSU

[中文](README.md) | **English**

> A modified Android Root manager based on [KernelSU](https://github.com/tiann/KernelSU) v3.3.2.

CoreXSU keeps all the original KernelSU v3.3.2 capabilities and adds improvements focused on **daily usability** and **module management**: custom app background, one-tap install/enable of the built-in LSPosed framework, batch enable/disable of modules, direct editing of module key-value config, and a cleaner look with its own package name.

- **Package name**: `io.github.corexsu` (can coexist with the official KernelSU manager)
- **App name**: CoreXSU
- **Baseline**: KernelSU v3.3.2
- **Target platform**: arm64, all 8 KMIs (android12-5.10 to android17-6.18, incl. android15-6.6)
- **Current status**: only the Manager is modified; kernel and ksud stay the same as official v3.3.2

---

## ✨ Features

### 🎨 Custom background
- Under **Settings → Theme → Custom background** you can **pick any image as the app background**; the image is copied into app-private storage and persisted.
- Adjust the background **opacity, horizontal/vertical position and zoom**; a small preview layer shows the whole image and the part currently visible on screen, and you can drag the highlighted box to reposition it.
- With a background enabled, page containers, top bars and bottom bars become transparent so the image shows through (works with both Miuix and Material UI).
- One-tap **remove custom background** to restore the default theme color.

### 🧩 Built-in LSPosed framework (toggleable)
- The APK bundles **ZygiskNext 1.5.3** and **LSPosed 2.2.3** module packages — no manual download or extra flashing needed.
- **Settings → Built-in LSPosed** switch:
  - **On**: automatically installs missing modules (`ksud module install`) and enables `zygisksu` / `zygisk_lsposed`; takes effect after reboot.
  - **Off**: disables both modules (keeps them installed so they can be re-enabled instantly).
  - Shows a "Root required" toast when not rooted.
- Requires a Zygisk environment; reboot after enabling for LSPosed to take effect.

### 🗂️ Enhanced module management
- Module page menu adds **Enable all / Disable all** (skips metamodules); shows a reboot hint or failure count afterwards.
- Every module card has a **Config** entry: view, add, edit, delete and clear persistent key-value config of that module (based on `ksud module config`, stored in `/data/adb/ksu/module_configs/<module_id>/`).
- The module config page also supports both Miuix and Material UI.

### 🔧 Existing capabilities
- Full Root management inherited from KernelSU v3.3.2: superuser grants, module installation and management, App Profile, SUSFS compatibility, dark/light themes, Material / Miuix dual UI, etc.
- Page structure, permissions and module mounting logic stay the same as upstream for easier future upstream sync.

---

## 📱 Usage

1. Install `CoreXSU_*-debug.apk` (or your own signed release build).
2. The app opens even without root: the Home page provides a **Settings** entry so you can try features such as custom background.
3. **LSPosed**: go to **Settings → Built-in LSPosed** and turn it on (needs Root); reboot to apply.
4. **Module config**: open the **Module** page and tap **Config** on the target module card to manage its key-value entries.

---

## 🛠️ Build

The Manager build requires: JDK 21, Android SDK (build-tools 37.0.0, platforms android-37), Android NDK 30.0.16248370, CMake 3.22.1/3.31.6, Gradle 9.9.3, and an arm64 ksud binary at `manager/app/src/main/jniLibs/arm64-v8a/libksud.so`.

```bash
# 1. Build ksud (needs Rust + cargo-ndk + NDK, target API 26)
export PATH=$HOME/.cargo/bin:$PATH
export ANDROID_NDK_HOME=$ANDROID_HOME/ndk/30.0.16248370
export ANDROID_NDK_ROOT=$ANDROID_NDK_HOME
export LIBCLANG_PATH=/usr/lib/llvm-18/lib
KSU_PACKAGE_NAME=io.github.corexsu cargo ndk -t arm64-v8a --platform 26 build --release -p ksud

# 2. Put it into the Manager's jniLibs
cp target/aarch64-linux-android/release/ksud manager/app/src/main/jniLibs/arm64-v8a/libksud.so

# 3. Build the Manager APK
cd manager
./gradlew :app:assembleDebug -PKSU_PACKAGE_NAME=io.github.corexsu -PKSU_NAME=CoreXSU
```

Output: `manager/app/build/outputs/apk/debug/CoreXSU_*-debug.apk`

> Note: ksud now defaults to the `io.github.corexsu` manager package name (`userspace/ksud/build.rs`; still overridable via the `KSU_PACKAGE_NAME` environment variable). After loading the kernel module, `late-load` force-stops and restarts the CoreXSU manager (with a `monkey` fallback) so the new process receives a fresh kernel `[ksu_driver]` fd. The rebuilt ksud links against Android API 26 so symbols such as `sigtimedwait` / `__system_property_read_callback` are available.

---

## ⚠️ Notes

- The APK bundles custom kernel modules for all 8 KMIs (`userspace/ksud/bin/aarch64/*_kernelsu.ko`, package `io.github.corexsu` + CoreXSU signature, version 32767), so late-load jailbreak tools such as Ghost Key recognize CoreXSU as the manager; if you build the kernel yourself with the official `KSU_PACKAGE_NAME=me.weishu.kernelsu`, the kernel will not recognize CoreXSU and you need to change the package name and rebuild the LKM.
- Built-in LSPosed needs Root and a Zygisk environment; the settings page opens without root, but the switch will ask for Root.
- The custom background image is stored in app-private storage and is removed when the app is uninstalled.
- Module config keys must match `^[a-zA-Z][a-zA-Z0-9._-]+$`, values are limited to 1MB, and each module can hold at most 32 entries (validated by ksud).
- This project is based on KernelSU (GPL-2.0 / GPL-3.0) and follows its licenses.

---

## 📋 Changelog

- **2026-12-19**: Removed hide-trace page; added custom background, built-in LSPosed framework (ZygiskNext + LSPosed), module key-value config management, and a Home settings entry when not rooted; rebuilt arm64 ksud and the Manager APK.
- **2026-12-20**: Version pinned to `v3.3.2-corexsu` (32767); bundled custom kernel modules for all 8 KMIs (package `io.github.corexsu` + CoreXSU signature) so Ghost Key jailbreak recognizes CoreXSU as the manager.
- **2026-12-23**: Fixed CoreXSU not showing root after Ghost Key jailbreak: ksud now defaults to package `io.github.corexsu`, and `late-load` restarts the CoreXSU manager (with `monkey` fallback) so it receives a fresh kernel driver fd.

---

## ⬇️ Download Manager

- **CoreXSU Manager APK (debug, arm64)**: [Download](https://github.com/Awilern/CoreXSU/releases/download/v3.3.2-corexsu/CoreXSU-v3.3.2-debug.apk) (version `v3.3.2-corexsu`, versionCode `32767`)
- Releases page: [v3.3.2-corexsu](https://github.com/Awilern/CoreXSU/releases/tag/v3.3.2-corexsu)
