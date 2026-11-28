<h1 align="center">MochiPod</h1>
<p align="center"><i>A little Tamagotchi for your iPod.</i></p>

MochiPod 是一个在 iPod Classic 上复刻拓麻歌子 V3 的游戏。装上 Rockbox，屏幕里就能住进一只黑白点阵的小家伙。

<p align="center">
  <img src="docs/images/native-scenes.png" width="384" alt="平安夜的访客、元旦烟花，以及 Bump 和 Sprint 的比赛画面">
  <img src="docs/images/simulator-scenes.png" width="384" alt="模拟器里的夏威夷之旅、棕榈树纪念品和给宝宝喂药的画面">
</p>

## 从一颗蛋开始

等蛋孵开，给它取个名字。饿了就在 Click Wheel 上滑到餐具，按一下中央键开饭。想一起玩的时候，有六款小游戏可选。去 Heading 里顶球，或是到 Sprint 里和别的角色赛跑。

小时候怎么照顾它，会影响它长成什么模样。等媒人上门，你可以答应这门亲事。过些日子，父母离开，屏幕里留下的宝宝就是你要照顾的下一代。

<p align="center">
  <img src="docs/images/eating-49.png" width="700" alt="49 个角色吃饭时的样子，每个角色下方标有名字">
</p>

## Download

**[下载 MochiPod 1.0.0-rc.3（ZIP）](https://github.com/colliderkkz/mochipod/raw/refs/heads/main/downloads/1.0.0-rc.3/mochipod-ipod6g-rockbox4.zip)** · [单独下载 .rock 插件](https://github.com/colliderkkz/mochipod/raw/refs/heads/main/downloads/1.0.0-rc.3/mochipod.rock)

这个候选版面向 **iPod Classic 7th Gen · Rockbox 4.0**。安装前请确认 `.rockbox/rockbox-info.txt` 里写着 `Target: ipod6g`。游戏已在 Rockbox 模拟器中测试，真机表现仍待验证。

把 ZIP 解压到 iPod 根目录。单独下载的插件放进 `.rockbox/rocks/games/`。安全弹出后，打开 **Plugins → Games → mochipod** 就能开始。升级前先备份旧插件和 `mochipod-*` 存档。

## Click Wheel

滑动滚轮选择，按中央键确认。短按 MENU 返回，在主画面按 MENU 打开菜单。想看看它饿不饿，在主画面轻按播放键就好。[更多按键与原版三键模式](docs/controls.md)

## Docs & credits

复刻规则、存档兼容性、构建方法和测试记录见[开发笔记](docs/development.md)。

游戏参考了 2006 年美版《Tamagotchi Connection V3》。感谢 MasterPengo 对照原机照片转录角色点阵，也感谢 AM71 整理版本分栏和画表镜像。提示音由游戏自行合成。[角色动作与素材来源](docs/fidelity/POSES.md) · [V3 原版说明书（PDF）](https://tamaplanet.com/images/docs/Tama_Manuals/tama_v3.pdf)

MochiPod 是非官方爱好者项目，与 Bandai 无关。
