# MochiPod · Android

把 MochiPod V3 装进口袋。第一次打开时，用上下键选生日和名字，用中央键逐项确认。蛋约一分钟后孵化，之后按原版节奏成长。游戏内保留英文菜单。这是以 Tamagotchi Connection V3 为参考的非官方同人项目。

<img src="screenshots/egg.png" width="210" alt="奶油白外壳与等待孵化的蛋"> <img src="screenshots/home.png" width="210" alt="午夜蓝外壳与成体宠物"> <img src="screenshots/heading.png" width="210" alt="Heading 小游戏">

### 安装与操作

在 Android 7.0 或更新版本上打开 [MochiPod 1.0.0 APK](downloads/MochiPod-1.0.0.apk)，按系统提示安装。也可以运行 `adb install -r android/downloads/MochiPod-1.0.0.apk`。覆盖安装保留宠物，卸载会删除本地存档。

| 按键 | 在游戏里的作用 |
|---|---|
| ▲ / ▼ | 模拟滚轮上一项 / 下一项，按住连续转动 |
| ◀ / ● / ▶ | 小游戏的 A / B / C；中央键同时负责确认 |
| MENU、系统返回 | 返回上层；主画面打开菜单。按住外壳 MENU 打开保存退出确认 |
| PLAY | 快速查看状态；时钟异常时按提示操作 |

原有 Classic V3 三键模式仍在 Settings → Controls 中。确认提示用中央键答 Yes、MENU 答 No。右上角「外壳」可以预览六种免费配色，点「使用」记住选择。游戏和外壳都可以离线使用。

### 构建与更新

需要 Python 3、JDK、Android SDK Platform 34、Build Tools 34.0.0 和 NDK r27c。把 JDK 的 bin 加入 PATH，设置 `ANDROID_HOME` 与 `ANDROID_NDK_HOME`。默认读取 SDK 的标准目录，可用 `ANDROID_JAR`、`ANDROID_BUILD_TOOLS` 指向单独安装的组件。本次使用 JDK 25，并用 `D8_JAR` 指向 R8 8.13.25 的 jar 以兼容该版编译器。

在仓库根目录运行 `python android/build.py`，产物为 `build/android/MochiPod.apk`。脚本直接使用 Java、NDK clang、D8、aapt2、zipalign 和 apksigner；APK 包含 ARM32、ARM64、x86 和 x86_64。

应用包名固定为 `org.mochipod.v3`。后续每次交付在 AndroidManifest.xml 中递增 versionCode，并更新玩家看到的 versionName。维护本分支时沿用首版签名。将本机用户目录下的 `.android/mochipod-signing` 加密备份；换机器时恢复该目录，或设置 `MOCHIPOD_SIGNING_DIR` 指向备份。私钥和口令仅在本地。仅在首次建立独立签名身份时使用 `python android/build.py --init-key`；用新证书签的包无法覆盖这次交付。

[功能对照与实测](VERIFICATION.md) · [角色动作来源](../docs/fidelity/POSES.md) · [素材与字体声明](NOTICES.txt)
