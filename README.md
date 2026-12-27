# CoreXSU

**中文** | [English](README_EN.md)

> 基于 [KernelSU](https://github.com/tiann/KernelSU) v3.3.2 的 Android Root 管理器二改版本，专注日常使用与模块管理。

CoreXSU 保留上游 Root 管理能力，并加入自定义背景、内置 LSPosed、模块批量启停与配置管理等功能；使用独立包名和 CoreXSU 签名，可与官方管理器共存。

| 项目 | 说明 |
|---|---|
| 包名 | `io.github.corexsu` |
| 应用名 | CoreXSU |
| 基线 | KernelSU v3.3.2 |
| 平台 | arm64，支持 8 个 KMI（android12-5.10 ~ android17-6.18，含 android15-6.6） |
| 版本 | `v3.3.2-corexsu`，versionCode `32767` |

---

## ✨ 功能特性

### 🎨 自定义背景
- 在「设置 → 主题设置 → 自定义背景」选择任意图片作为应用背景，图片会复制到应用私有目录并持久化。
- 支持调整背景**透明度、水平/垂直位置和缩放**；小预览层会实时显示整体背景与当前屏幕可见区域，可拖动亮框直接调整位置。
- 背景开启时，页面容器、顶栏、底栏自动透明化，让背景图完整透出，兼容 Miuix 与 Material 两套 UI。
- 支持一键**移除自定义背景**，恢复默认主题底色。

### 🧩 内置 LSPosed 框架（可开关）
- APK 内置 **ZygiskNext 1.5.3** 与 **LSPosed 2.2.3** 两个模块包，无需手动下载或额外刷入。
- 「设置 → 内置 LSPosed」开关：
  - **打开**：自动检测并安装缺失模块（`ksud module install`），随后启用 `zygisksu` / `zygisk_lsposed`，重启后生效。
  - **关闭**：禁用两个模块（保留安装，可随时重新启用）。
  - 无 root 时会提示需要 Root 权限。
- 依赖 Zygisk 环境；首次开启后需重启设备使 LSPosed 生效。

### 🗂️ 模块管理增强
- 模块页菜单新增「**全部启用 / 全部禁用**」（自动跳过元模块），操作后提示需要重启或失败数量。
- 每个模块卡片新增「**配置**」入口，支持查看、新增、编辑、删除、清空模块的持久键值配置（基于 `ksud module config`，数据存于 `/data/adb/ksu/module_configs/<module_id>/`）。
- 模块配置页面同样提供 Miuix / Material 双套 UI。

### 📱 无 root 体验
- 未 root 时也可打开应用，首页提供「设置」入口，可先体验自定义背景等功能。
- 非完整 Root 模式下会减少预加载页面，避免设置页卡顿或无响应。

### 🔔 版本更新
- 应用启动后从 GitHub Release（`Awilern/CoreXSU`）检查 CoreXSU 新版本，首页以提示卡片显示新版本号。
- 点击卡片可查看更新日志，确认后由浏览器打开 Release 中的 APK 下载链接；不做应用内下载/安装，不申请安装未知应用权限。
- 同版本（versionCode 固定 `32767`）通过替换 Release 资产并更新其 `updated_at` 触发提示，同时兼容资产/标签中的 4~6 位构建号比较。

### 🔧 上游能力
- 基于 KernelSU v3.3.2 的完整 Root 管理：超级用户授权、模块安装与管理、App Profile、SELinux hide、深色/浅色主题、Material / Miuix 双 UI 等。
- 页面结构、权限与模块挂载逻辑与上游保持一致，便于后续跟进上游更新。

---

## 🚀 使用说明

1. 安装 `CoreXSU_*-debug.apk`（或你自行签名的 release 包）。
2. 未 root 时也可打开应用：首页会提供「设置」入口，可先体验自定义背景等功能。
3. **LSPosed**：进入「设置 → 内置 LSPosed」打开开关（需要 Root），重启后生效。
4. **模块配置**：进入「模块」页，在目标模块卡片点击「配置」即可管理键值。

---

## 🛠️ 构建

Manager 构建需要：JDK 21、Android SDK（build-tools 37.0.0、platforms android-37）、Android NDK 30.0.16248370、CMake 3.22.1/3.31.6、Gradle 9.9.3，以及位于 `manager/app/src/main/jniLibs/arm64-v8a/libksud.so` 的 arm64 ksud 二进制。

```bash
# 1. 构建 ksud（需要 Rust + cargo-ndk + NDK，目标 API 26）
export PATH=$HOME/.cargo/bin:$PATH
export ANDROID_NDK_HOME=$ANDROID_HOME/ndk/30.0.16248370
export ANDROID_NDK_ROOT=$ANDROID_NDK_HOME
export LIBCLANG_PATH=/usr/lib/llvm-18/lib
KSU_PACKAGE_NAME=io.github.corexsu cargo ndk -t arm64-v8a --platform 26 build --release -p ksud

# 2. 放入 Manager 的 jniLibs
cp target/aarch64-linux-android/release/ksud manager/app/src/main/jniLibs/arm64-v8a/libksud.so

# 3. 构建 Manager APK
cd manager
./gradlew :app:assembleDebug -PKSU_PACKAGE_NAME=io.github.corexsu -PKSU_NAME=CoreXSU
```

产物：`manager/app/build/outputs/apk/debug/CoreXSU_*-debug.apk`

> 说明：ksud 的默认管理器包名已改为 `io.github.corexsu`（`userspace/ksud/build.rs`，仍可用环境变量 `KSU_PACKAGE_NAME` 覆盖），并且在 `late-load` 加载内核模块后会 `am force-stop` 并重新启动 CoreXSU 管理器（失败时用 `monkey` 兜底），让新进程重新获得内核 `[ksu_driver]` fd。重新编译的 ksud 使用 Android API 26 链接，以提供 `sigtimedwait` / `__system_property_read_callback` 等符号。

---

## ⚠️ 注意事项

- APK 内置了全部 8 个 KMI 的自定义内核模块（`userspace/ksud/bin/aarch64/*_kernelsu.ko`，包名 `io.github.corexsu` + CoreXSU 签名、版本 32767），Ghost Key 等走 late-load 的越狱工具加载后会识别 CoreXSU 为管理器；如果自行编译内核并沿用官方 `KSU_PACKAGE_NAME=me.weishu.kernelsu`，则内核不会识别 CoreXSU，需要改包名并重建 LKM。
- 内置 LSPosed 需要 Root 与 Zygisk 环境；无 root 时设置页可打开，但开关会提示需要 Root。
- 自定义背景图片保存在应用私有目录，卸载应用后会被清除。
- 模块配置的键名需符合 `^[a-zA-Z][a-zA-Z0-9._-]+$`，值最长 1MB，每个模块最多 32 项（由 ksud 校验）。
- 本项目基于 KernelSU（GPL-2.0 / GPL-3.0），遵循其许可证。

---

## 🔗 相关链接

- **本仓库**：https://github.com/Awilern/CoreXSU
- **上游 KernelSU**：https://github.com/tiann/KernelSU
- **KernelSU 文档**：https://kernelsu.org/

---

## 📋 更新记录

- **2026-12-27**：修复无 root / 未激活状态下的启动与切页卡顿：把 full-featured 能力判断改为进程级缓存并在 IO 线程刷新，不再在主线程反复做 root shell 握手；新增 `CapabilitiesTest` 单测。
- **2026-12-27**：新增通过 GitHub Release 检查 CoreXSU 更新：应用启动后请求 `releases/latest`，首页提示新版本并跳转浏览器下载 APK（不做应用内下载/安装）；同版本时按 Release 资产 `updated_at` 与已安装 APK 更新时间比较。
- **2026-12-25**：优化模块配置页稳定性；修复无 root / 未激活时设置页卡顿与不可达问题；自定义背景并入主题设置，支持透明度、位置、缩放与位置预览；完成 Manager 分层重构。
- **2026-12-23**：修复 Ghost Key 越狱后管理器不显示 Root 的问题：ksud 默认包名改为 `io.github.corexsu`，`late-load` 后正确重启 CoreXSU 管理器以重新获取内核驱动 fd（失败时 `monkey` 兜底）。
- **2026-12-20**：版本号固定为 `v3.3.2-corexsu`（32767）；内置全部 8 个 KMI 的自定义内核模块（包名 `io.github.corexsu` + CoreXSU 签名），Ghost Key 越狱后可识别 CoreXSU 为管理器。
- **2026-12-19**：移除隐藏与痕迹页面；新增自定义背景、内置 LSPosed 框架（ZygiskNext + LSPosed）、模块键值配置管理、首页无 root 设置入口；重建 arm64 ksud 与 Manager APK。

---

## ⬇️ 下载管理器

- **CoreXSU 管理器 APK（debug，arm64）**：[下载](https://github.com/Awilern/CoreXSU/releases/download/v3.3.2-corexsu/CoreXSU-v3.3.2-debug.apk)（版本 `v3.3.2-corexsu`，versionCode `32767`）
- 发布页：[v3.3.2-corexsu](https://github.com/Awilern/CoreXSU/releases/tag/v3.3.2-corexsu)
