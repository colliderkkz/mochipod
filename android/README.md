# MochiPod · Android

把 MochiPod V3 装进口袋。第一次打开时，用 LCD 两侧的小箭头选生日和名字，点当前项确认。经典模式用 A 选择、B 确认。蛋约一分钟后孵化，之后按原版节奏成长。游戏内保留英文菜单。这是以 Tamagotchi Connection V3 为参考的非官方同人项目。

## 安装 1.2.0

适用于 Android 7.0 及以上。已有玩家可直接覆盖安装，保留宠物存档和设置。使用 adb 时，在仓库根目录运行 `adb install -r android/downloads/MochiPod-1.2.0.apk`。

**[下载 1.2.0 签名 APK](downloads/MochiPod-1.2.0.apk)** · [测试记录与校验值](VERIFICATION.md)

## 在掌机上操作

| 交互模式 | 操作 |
|---|---|
| 经典三键（Classic） | A 选择下一项，B 确认，C 返回或取消。游戏中的 Center 对应 B，MENU 对应 C 或系统返回。 |
| 触屏（Touch） | 原版 LCD 按 4:3 放大居中。点图标进入功能，点当前项目确认，点像素箭头翻页。向右滑动或使用系统返回手势回到上层，在主画面可用同样的手势打开 Menu。 |

新安装默认启用触屏。从 1.0.x 升级默认保留经典三键，从 1.1.x 升级沿用已选模式。在主画面按系统返回打开 Menu，进入 **Settings → Interaction** 切换，选择立即生效并保存。经典模式长按 A 可连续选择，主画面长按 B 可打开状态页，普通菜单中长按 C 可打开保存退出确认。

Get 点篮子换道；Bump 点 PUSH B 提示及力度条；Flag 按提示点实心旗、空心旗或依次点两旗，假旗时等待；Heading 点空道的箭头移动，点角色起跳；Memory 在 COPY 出现后按顺序点方向；Sprint 连点己方跑道。结算后点 WIN / END 返回。

<img src="screenshots/1.2.0/home.png" width="190" alt="纯触屏主画面"> <img src="screenshots/1.2.0/classic.png" width="190" alt="经典模式机身与三键"> <img src="screenshots/1.2.0/memory.png" width="190" alt="Memory 在 COPY 阶段显示三个方向输入">

## 外壳与桌面图标

**六款外壳**　经典模式点主界面右上角的三色圆点，预览奶油白、樱花粉、薄荷绿、梦幻紫、经典银和午夜蓝，点「使用」保存。触屏模式在 **Settings → LCD Color** 选择同一组主题，颜色应用于 LCD 和周围背景。

**九款桌面图标**　在 **Settings → App Icon** 选择。默认是奶油麻薯，图标与机身外壳可自由搭配。触屏模式可直接点预览，经典模式用 A 移动、B 应用、C 返回。部分桌面需要片刻刷新。

<img src="icons/preview.png" width="480" alt="九款像素桌面图标：奶油麻薯、草莓牛奶、薄荷苏打、蓝莓奶霜、柠檬布丁、海盐汽水、经典银、午夜蓝、蜜桃果冻">

[六款外壳截图](screenshots/1.0.1/shells.jpg) · [九款原始像素 PNG](icons/MochiPod-pixels.zip) · [Android 桌面实际效果](screenshots/1.1.1/launcher-nine.png)

## 测试范围

本版在 Android 11 和 13 的 AOSP 模拟器上实测。六款小游戏均用纯触屏得分并结算，四种屏幕尺寸通过触区检查，1.1.1 覆盖升级前后的存档槽校验值一致。Android 7.x 桌面、ARM 真机手感与音频延迟，以及各厂商桌面的刷新时间、快捷方式保留和主题着色效果尚未实机验证。[逐项测试记录](VERIFICATION.md)

### 构建与更新

需要 Python 3、JDK、Android SDK Platform 34、Build Tools 34.0.0 和 NDK r27c。把 JDK 的 bin 加入 PATH，设置 `ANDROID_HOME` 与 `ANDROID_NDK_HOME`。默认读取 SDK 的标准目录，可用 `ANDROID_JAR`、`ANDROID_BUILD_TOOLS` 指向单独安装的组件。本次使用 JDK 25，并用 `D8_JAR` 指向 R8 8.13.25 的 jar 以兼容该版编译器。

在仓库根目录运行 `python android/build.py`，产物为 `build/android/MochiPod.apk`。脚本直接使用 Java、NDK clang、D8、aapt2、zipalign 和 apksigner；APK 包含 ARM32、ARM64、x86 和 x86_64。

应用包名固定为 `org.mochipod.v3`。后续每次交付在 AndroidManifest.xml 中递增 versionCode，并更新玩家看到的 versionName。维护本分支时沿用首版签名。将本机用户目录下的 `.android/mochipod-signing` 加密备份；换机器时恢复该目录，或设置 `MOCHIPOD_SIGNING_DIR` 指向备份。私钥和口令仅在本地。仅在首次建立独立签名身份时使用 `python android/build.py --init-key`；用新证书签的包无法覆盖这次交付。

[功能对照与实测](VERIFICATION.md) · [角色动作来源](../docs/fidelity/POSES.md) · [素材与字体声明](NOTICES.txt)
