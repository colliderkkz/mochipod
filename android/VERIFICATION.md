# Android 移植核对

基准为 `a3b42b76dc70cbaf015705c67e715dc37a7d3bb0`。开发前，远端 main 与已有 MochiPod-apk 均指向此提交。Android 构建直接编译这一版的 C 源文件，包括 rockbox.c 的游戏循环；平台适配位于 native/adapter.c。Java 外壳使用系统 Activity、Canvas 和 AudioTrack，便于使用 SDK 直接构建。Android APK 不依赖 Rockbox 固件、Kotlin 运行库或第三方手游引擎。

## 功能对照

| 原版范围 | Android 接法 | 核对方式 |
|---|---|---|
| 生日、用户名、孵化、命名、成长、进化、老年及死亡 | game.c、characters.c、growth.c 和角色表原样编译 | APK 从空档孵化并命名；用临近进化的青少年 v12 档启动后，APK 自行结算为成年。宿主回归覆盖 1,000 条成长路线 |
| 饱腹、心情、年龄、体重、训练、失误、清理、医疗、睡眠、暂停和状态页 | 复用属性、作息、护理判定及原版 UI | 模拟器打开十个主图标，检查餐食、小食、厕所、灯光、用药、管教和状态；宿主覆盖 47 种作息及亲子用药 |
| 六款游戏及阶段、体重门槛、分数和报酬 | play.c、wheel.c 与 ui.c 共用；帧率沿用原循环的每秒八拍 | 六款逐个用虚拟键取得正分并进入结算，Get / Bump / Flag / Heading / Memory / Sprint 实测得分分别为 4 / 1 / 1 / 1 / 1 / 1；宿主检查 49 种形态的体重门槛 |
| 商店、餐食、物品、道具动作、旅行、密码、纪念品、捐款 | shop.c、物品表、图案与库存序列化共用 | APK 打开商店、柜台暗码、密码、背包、纪念品与捐款界面；宿主测试 95 件商品、旅行票及奖励 |
| 婚配、宝宝、离家、交接、继承、家谱、图鉴与收藏 | family.c 与原来的持久化事件共用 | 使用求婚和交接状态夹具，在 APK 中确认婚配、出生及接手下一代，读取档案验证世代和家谱计数。宿主回归连续四代及满容量家谱 |
| 菜单、原生与三键模式、确认、诊断、时钟、新游戏、退出、CONNECT 提示 | 复用原版页面栈、Click Wheel 解码及所有确认逻辑 | 模拟器切换两种模式并读回设置，验证确认、返回、长按、取消、双指和退出。CONNECT 继续显示原版 Infrared only |
| 角色、动画、商品图、字体、节令和绘画 | lcd.c 和全部引用的点阵表生成原始 320×240 单色帧。Java 只展开位平面和换色 | 模拟器截图检查画面及六款游戏；原有显示套件检查 26,737 帧与四个诊断页 |
| 音效、静音、音量与旗帜长短音 | sound.c 决定频率、音长和音量，AudioTrack 播放采样音 | 宿主检验事件、静音和音量存档。模拟器关闭宿主音频输出，真机听感待验 |
| 双槽、旧档迁移、离线推进、异常时间确认 | 复用 save.c、rtc_guard.c 与原平台提交顺序。私有目录暂存、同步、校验、重命名；使用系统当地时间与包含休眠的单调时钟 | 设备校验 936 字节 v12 档及 CRC，验证坏掉一个槽后的恢复、回拨时的暂停、二次确认和恢复。宿主覆盖旧格式、时间跳变与长离线 |
| Android 外壳 | 六套外壳、边框、按键、文字和 LCD 色值；独立 SharedPreferences | 六套分别选择、保存、离开并重开，读取偏好并截屏。宠物在切换期间正常孵化 |

## 设备实测

2026-12-01，Windows WHPX 上的 AOSP Android 11（API 30）模拟器。使用本地签名 APK，通过 adb 安装。测试档只放在这台专用模拟器。游戏代码没有快速成长或调试入口。

- 冷启动、空档创建、正常退出、Home 后回到同一菜单、后台杀进程并冷启动、同签名覆盖安装均完成。生命周期回归检查进程 PID、存档序号和宠物字段。
- 输入经过 Android 触摸分发。测试包括两个同时按下的触点、滑出 MENU 后取消、系统返回以及按住 MENU 后松开。退出确认仍需再按中央键。
- 测量 720×1280、1080×2160、1080×2400、800×1000。八个控件的边界均在可见区域内且互不重叠。截取 LCD 得到 640×480、960×720、960×720、532×399，每种尺寸均恰有两种像素颜色。另启用高刘海仿真并复核控件位置。
- 同一个 APK 在 x86 与 x86_64 进程分别启动。另两个 ARM ABI 已构建；ARM 真机、不同厂商的手势导航、长时间耗电和音频延迟仍待实机验证。
- 条件性内容使用临界档或宿主回归核对。未在手机上以自然时间连续饲养完整四代，也未逐个触发每种角色的每件道具动画。

[截图目录](screenshots/) · [六款游戏](screenshots/games.jpg) · [菜单实测](screenshots/menus.jpg) · [六款结算](screenshots/scores.jpg)

打开模拟器中的游戏，关闭主题选择器，在装有 Pillow 和 adb 的电脑运行 `python android/tests/display.py emulator-5580` 可复查当前分辨率的画面和按键边界；设备序列号按实际替换。原版回归可在有 GCC 的仓库根目录运行 `python tools/test.py`。Windows 和 WSL 均完成全部 11 个套件，其中包括 7 天及 30 天回放。Android 提交仅位于 android/ 下，Rockbox 源码、构建脚本和已发布插件与基准一致。

## 来源和分发

角色与参考形象出自 Bandai 的 Tamagotchi Connection V3。角色动作来自 MasterPengo 按原机照片制作的转录，AM71 整理过图表。画稿还使用了 Tama Zone 的社区对照资料。来源表证明图像的出处，现有材料未提供将这些角色和图稿随 APK 再分发的明确许可，小范围非商业体验仍有授权风险。[逐角色来源表](../docs/fidelity/POSES.md) · [Teletchi 来源页](https://www.spriters-resource.com/lcd_handhelds/tamagotchiconnectionversion3/asset/142594/) · [社区画稿表](https://tamaplanet.com/images/TamaZone/Assorted-Project-Zone-Charts/tablefordrawings3gw5.gif)

Fixed、Namil 与 Clean 字体取自 Rockbox 4.0。原项目标注前两者为公有领域，Clean 的版权及许可文字保留在源码、项目声明和 APK 的 assets/NOTICES.txt 中。旋律来自原项目 sound.c。基准仓库没有顶层 LICENSE，原项目代码的对外再许可范围也需由作者确认。[字体头注](../src/render/fonts.inc) · [声明全文](NOTICES.txt)

## 安装包身份

- 包名 `org.mochipod.v3`，版本 1.0.0（1），最低 API 24，目标 API 34。aapt 检查未列出请求权限。
- 已通过 apksigner 的 v2、v3 验签。证书 SHA-256 为 `72711477e8b04df25c52d686a9cd885da5f46728f8d85855701af70d13feb402`。
- 本次 APK 的 SHA-256 为 `f5eec4d4e9a28f7c16209b0c432af28bbb9878c64f25acfa2389141e495f57a2`。
