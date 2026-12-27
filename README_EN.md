# CoreXSU

[中文](README.md) | **English**

> A modified Android Root manager based on [KernelSU](https://github.com/tiann/KernelSU) v3.3.2, focused on daily usability and module management.

CoreXSU keeps the upstream Root management capabilities and adds a custom app background, built-in LSPosed, batch module control, and module configuration management. It uses its own package name and CoreXSU signature, so it can coexist with the official manager.

| Item | Description |
|---|---|
| Package name | `io.github.corexsu` |
| App name | CoreXSU |
| Baseline | KernelSU v3.3.2 |
| Platform | arm64, all 8 KMIs (android12-5.10 to android17-6.18, incl. android15-6.6) |
| Version | `v3.3.2-corexsu`, versionCode `32767` |

---

## ✨ Features

### 🎨 Custom background
- Pick any image as the app background under **Settings → Theme → Custom background**; the image is copied into app-private storage and persisted.
- Adjust the background **opacity, horizontal/vertical position and zoom**; a small preview layer shows the whole image and the part currently visible on screen, and you can drag the highlighted box to reposition it.
- With a background enabled, page containers, top bars and bottom bars become transparent so the image shows through (works with both Miuix and Material UI).
- One-tap **remove custom background** restores the default theme color.

### 🧩 Built-in LSPosed framework (toggleable)
- The APK bundles **ZygiskNext 1.5.3** and **LSPosed 2.2.3** module packages — no manual download or extra flashing needed.
- **Settings → Built-in LSPosed** switch:
  - **On**: automatically installs missing modules (`ksud module install`) and enables `zygisksu` / `zygisk_lsposed`; takes effect after reboot.
  - **Off**: disables both modules (keeps them installed so they can be re-enabled instantly).
  - Shows a "Root required" toast when not rooted.
- Requires a Zygisk environment; reboot after enabling for LSPosed to take effect.

### 🗂️ Enhanced module management
- The Module page menu adds **Enable all / Disable all** (skips metamodules); shows a reboot hint or failure count afterwards.
- Every module card has a **Config** entry: view, add, edit, delete and clear persistent key-value config of that module (based on `ksud module config`, stored in `/data/adb/ksu/module_configs/<module_id>/`).
- The module config page also supports both Miuix and Material UI.

### 📱 No-root experience
- The app opens even without root: the Home page provides a **Settings** entry so you can try features such as custom background.
- In non-full Root mode it reduces preloaded pages to avoid a laggy or unresponsive Settings page.

### 🔔 App updates
- On app launch, CoreXSU checks for a new version from GitHub Releases (`Awilern/CoreXSU`) and shows a notice card on the Home page with the release version name.
- Tapping the card shows the changelog; after confirmation the browser opens the APK download link from the Release. There is no in-app download/install and no request-install-packages permission.
- With the fixed versionCode (`32767`), replacing the Release asset updates its `updated_at` and triggers the notice; 4–6 digit build numbers in the tag/asset name are also compared when present.

### 🔧 Upstream capabilities
- Full Root management inherited from KernelSU v3.3.2: superuser grants, module installation and management, App Profile, SELinux hide, dark/light themes, Material / Miuix dual UI, etc.
- Page structure, permissions and module mounting logic stay close to upstream for easier future sync.

---

## 🚀 Usage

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

## 🔗 Links

- **This repository**: https://github.com/Awilern/CoreXSU
- **Upstream KernelSU**: https://github.com/tiann/KernelSU
- **KernelSU docs**: https://kernelsu.org/

---

## 📋 Changelog

- **2026-12-27**: Fixed startup and page-switch jank when not rooted / not activated: the full-featured capability check is now a process-wide cache refreshed on an IO thread instead of repeated root shell handshakes on the main thread; added `CapabilitiesTest` unit tests.
- **2026-12-27**: Added GitHub Release update check for CoreXSU: on launch the app requests `releases/latest`, shows the new version on the Home page and opens the APK download in the browser (no in-app download/install); for the same version it compares the Release asset `updated_at` with the installed APK's update time.
- **2026-12-25**: Improved module config page stability; fixed a laggy/unreachable Settings page when not rooted or not activated; merged custom background into Theme settings with opacity, position, zoom and position preview; completed Manager layering refactoring.
- **2026-12-23**: Fixed CoreXSU not showing root after Ghost Key jailbreak: ksud now defaults to package `io.github.corexsu`, and `late-load` restarts the CoreXSU manager (with a `monkey` fallback) so it receives a fresh kernel driver fd.
- **2026-12-20**: Version pinned to `v3.3.2-corexsu` (32767); bundled custom kernel modules for all 8 KMIs (package `io.github.corexsu` + CoreXSU signature) so Ghost Key jailbreak recognizes CoreXSU as the manager.
- **2026-12-19**: Removed the hide-trace page; added custom background, built-in LSPosed framework (ZygiskNext + LSPosed), module key-value config management, and a Home settings entry when not rooted; rebuilt arm64 ksud and the Manager APK.

---

## ⬇️ Download Manager

- **CoreXSU Manager APK (debug, arm64)**: [Download](https://github.com/Awilern/CoreXSU/releases/download/v3.3.2-corexsu/CoreXSU-v3.3.2-debug.apk) (version `v3.3.2-corexsu`, versionCode `32767`)
- Releases page: [v3.3.2-corexsu](https://github.com/Awilern/CoreXSU/releases/tag/v3.3.2-corexsu)
