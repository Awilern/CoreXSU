# CoreXSU

基于 [KernelSU](https://github.com/tiann/KernelSU) v3.3.2 的隐藏性分支，重点增强 Manager 的痕迹隐藏与调试能力。

- 包名：`io.github.corexsu`（可与官方 KernelSU 管理器共存）
- 应用名：CoreXSU
- 来源基线：KernelSU v3.3.2

## 主要改动

### 隐藏与痕迹管理
- 新增「隐藏与痕迹管理」页面（Miuix / Material 双 UI），集中管理：
  - SELinux 修改隐藏（`selinux_hide`）
  - 内核级模块卸载（`kernel_umount`）
  - SU 日志（`sulog`）
  - 传统 SU 兼容（`su_compat`）
  - ADB Root、Shell 仅 ADB 可 su、默认卸载模块
- **一键隐藏**：一次开启推荐的隐藏配置并保存。
- **一键清空 SU 日志**（带确认弹窗）。
- **SUSFS**：
  - 内置 `susfs_guard_lkm-android15-6.6.ko` 资产（v2.4.0-r8，aarch64）。
  - 页面内「加载 SUSFS / 卸载 SUSFS」按钮，按当前 KMI 选择资产并复制到 `/data/adb/ksu/susfs/`，通过 `ksud insmod` 加载、`rmmod susfs_guard_lkm` 卸载。
  - 自动探测 `/proc/susfs_*` 节点并显示加载状态与版本。

### 调试入口
- 无 root / 未安装 KernelSU 时，**首页**显示「隐藏与痕迹（调试预览）」入口，进入预览模式：所有控件可操作、切换本地模拟，方便测试 UI。
- 设置页同样提供「隐藏与痕迹（调试预览）」入口；无 manager 认同时自动进入预览模式。

### 模块管理增强
- 模块页菜单新增「全部启用 / 全部禁用」（跳过元模块），执行后提示重启生效或失败数量。

### 品牌与链接
- 应用图标：绿色 V 形图标。
- 首页「支持/GitHub 仓库」「CoreXSU」与关于页源码链接均指向本仓库。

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
- SUSFS 加载需要真机 root 与对应 KMI 的内核模块；未 root 时只可用于预览 UI。
- 本项目基于 KernelSU（GPL-2.0 / GPL-3.0），遵循其许可证。

## 相关链接

- 仓库：https://github.com/Awilern/CoreXSU
- 上游：https://github.com/tiann/KernelSU
