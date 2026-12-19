# CoreXSU

基于 [KernelSU](https://github.com/tiann/KernelSU) v3.3.2 的 Android Root 管理器二改版本。

- 包名：`io.github.corexsu`（可与官方 KernelSU 管理器共存）
- 应用名：CoreXSU
- 来源基线：KernelSU v3.3.2

## 主要改动

### 自定义背景
- 设置页可**选择任意图片作为应用背景**，自动复制到应用私有目录并持久化；应用内所有页面（Miuix / Material）均透明化让背景透出。
- 支持随时**移除自定义背景**，恢复默认主题底色。

### 内置 LSPosed 框架
- APK 内置 **ZygiskNext 1.5.3 + LSPosed 2.2.3** 两个模块包（`assets/lsp/`），无需手动下载。
- 设置页提供**内置 LSPosed 开关**：
  - 打开：通过 `ksud module install` 自动安装缺失模块并启用，重启后生效。
  - 关闭：禁用两个模块（保留安装，可随时重新启用）。
  - 无 root 时会提示需要 Root 权限。

### 模块管理增强
- 模块页菜单新增「全部启用 / 全部禁用」（跳过元模块），执行后提示重启生效或失败数量。

### 品牌与链接
- 应用图标：绿色 V 形图标。
- 首页「GitHub 仓库」「CoreXSU」与关于页源码链接均指向本仓库。
- 无 root / 未识别 manager 时，首页提供「设置」入口，方便进入设置页。

## 构建

Manager（需要 JDK 21、Android SDK、NDK 30、ARM 版 build-tools/CMake；完整环境与排错见本机开发记录）：

```bash
cd manager
./gradlew :app:assembleDebug -PKSU_PACKAGE_NAME=io.github.corexsu -PKSU_NAME=CoreXSU
```

产物：`manager/app/build/outputs/apk/debug/CoreXSU_*-debug.apk`

内核与 ksud 与官方 KernelSU v3.3.2 保持一致（当前只改了管理器）。

## 说明

- 目前内核包名 `KSU_PACKAGE_NAME` 仍为官方 `me.weishu.kernelsu`，因此新包名管理器可与官方管理器共存，但内核不会把它识别为 manager；如需完整管理器识别，需要改内核包名并重编 LKM。
- 内置 LSPosed 需要 Root 与 Zygisk 环境；无 root 时设置页仍可打开，但开关会提示需要 Root。
- 本项目基于 KernelSU（GPL-2.0 / GPL-3.0），遵循其许可证。

## 相关链接

- 仓库：https://github.com/Awilern/CoreXSU
- 上游：https://github.com/tiann/KernelSU
