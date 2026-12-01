# MochiPod · Android

把 MochiPod V3 装进口袋。第一次打开时，用左边的 A 键选生日和名字，用中间的 B 键逐项确认。蛋约一分钟后孵化，之后按原版节奏成长。游戏内保留英文菜单。这是以 Tamagotchi Connection V3 为参考的非官方同人项目。

<img src="screenshots/1.0.2/home.png" width="240" alt="樱花粉三键机身">

### 安装与操作

在 Android 7.0 或更新版本上打开 [MochiPod 1.1.1 APK](downloads/MochiPod-1.1.1.apk)，按系统提示安装。也可以运行 `adb install -r android/downloads/MochiPod-1.1.1.apk`。覆盖安装保留宠物，卸载会删除本地存档。

**1.1.1 应用图标**　在 Settings → App Icon 中选择九款像素掌机图标。默认款是奶油麻薯，勾号标记当前使用的图标。触屏模式可直接点预览，两种模式都可用 A 移动、B 应用、C 返回。桌面图标和机身外壳分别保存。切换后桌面可能需要片刻刷新。

[九款预览](icons/preview.png) · [原始像素 PNG](icons/MochiPod-pixels.zip) · [模拟器桌面效果](screenshots/1.1.1/launcher-nine.png)

**1.1.0 交互更新**　新安装默认可以直接点主画面的功能图标。在餐食、商店和道具页面，点左右像素箭头浏览，点当页的项目确认。状态页也可以点内容翻到下一页。游戏内的菜单沿用英文。

已有玩家覆盖安装后默认使用三键。要切换，按系统返回打开 Menu，进入 Settings → Interaction。选 Classic（经典模式）或 Touch（触屏模式），按 B 确认。设置立即生效并保存在本机。Touch 下也可以随时使用三键。桌面图标已更新为像素宠物掌机。

| 按键 | 在游戏里的作用 |
|---|---|
| A（左） | 选择下一项，按住连续选择；游戏中为左键 |
| B（中） | 确认；游戏中为中键；在主画面或状态页长按可切换状态 |
| C（右） | 返回或取消；游戏中为右键；在普通菜单长按打开保存退出确认 |
| 系统返回 | 返回上层，在主画面打开菜单，也可用于离开进行中的小游戏 |

原版画面中的 Center 对应 B，MENU 对应 C 或系统返回。确认提示用 B 答 Yes、C 答 No。时钟异常时按屏幕提示操作。轻点屏幕右上角的三色圆点 预览六种外壳，点「使用」保存。游戏与主题都可离线使用。

### 构建与更新

需要 Python 3、JDK、Android SDK Platform 34、Build Tools 34.0.0 和 NDK r27c。把 JDK 的 bin 加入 PATH，设置 `ANDROID_HOME` 与 `ANDROID_NDK_HOME`。默认读取 SDK 的标准目录，可用 `ANDROID_JAR`、`ANDROID_BUILD_TOOLS` 指向单独安装的组件。本次使用 JDK 25，并用 `D8_JAR` 指向 R8 8.13.25 的 jar 以兼容该版编译器。

在仓库根目录运行 `python android/build.py`，产物为 `build/android/MochiPod.apk`。脚本直接使用 Java、NDK clang、D8、aapt2、zipalign 和 apksigner；APK 包含 ARM32、ARM64、x86 和 x86_64。

应用包名固定为 `org.mochipod.v3`。后续每次交付在 AndroidManifest.xml 中递增 versionCode，并更新玩家看到的 versionName。维护本分支时沿用首版签名。将本机用户目录下的 `.android/mochipod-signing` 加密备份；换机器时恢复该目录，或设置 `MOCHIPOD_SIGNING_DIR` 指向备份。私钥和口令仅在本地。仅在首次建立独立签名身份时使用 `python android/build.py --init-key`；用新证书签的包无法覆盖这次交付。

[功能对照与实测](VERIFICATION.md) · [角色动作来源](../docs/fidelity/POSES.md) · [素材与字体声明](NOTICES.txt)
