# Device: Quick Insert Slots

[![release](https://img.shields.io/github/v/release/PureWOODs/quick-insert-slots?label=release)](https://github.com/PureWOODs/quick-insert-slots/releases/latest)
[![license](https://img.shields.io/github/license/PureWOODs/quick-insert-slots)](https://github.com/PureWOODs/quick-insert-slots/blob/main/LICENSE)
![Bitwig](https://img.shields.io/badge/Bitwig-6.1.4%20%E2%80%93%206.1.7%20%C2%B7%20Windows%20x64-1f6feb)

[English](README.md) · **中文**

给 Bitwig 加快捷插入槽：面板上有若干格子，每个格子记住一样东西 —— Bitwig 自带设备、预设
（`.bwpreset`）、整条效果链、VST3 或 CLAP 插件。点面板格子、右键设备菜单、按你绑的键，或用 Commander，
都能把它插进当前轨道。

**主要用法是绑快捷键。** 把你最常用的那几样东西存进槽位，每个槽位绑一个键（比如
`Ctrl+Alt+1` = Pro-Q 4、`Ctrl+Alt+2` = Serum、`Ctrl+Alt+3` = 你常用的压缩链），之后在任何轨道上
按键，它就直接插进当前轨道——不用开浏览器、不用找设备面板、不用鼠标。常用插件从「翻找」变成
「一键」。

不需要在轨道上放一个 Bitwig 设备，也没有信号要连：槽位住在 mod 里，面板就是看它们的地方。

> **这个 mod 需要 [Patchbay](https://github.com/shaboogen-dev/Patchbay)** —— 一个开源的（MIT）Bitwig
> 第三方 mod 加载器，不是 Bitwig 官方的东西。mod 就是一个文件夹，Patchbay 启动 Bitwig 时把它载入内存，
> 不会修改 Bitwig 本身。没有 Patchbay，这个 zip 什么也不会做。

## 快速开始

1. 装 [Patchbay](https://github.com/shaboogen-dev/Patchbay) 0.36 或更新，把这个 zip 导入，从 Patchbay 启动 Bitwig。
2. 在 Bitwig 浏览器里右键插件、设备或预设 → **Add to Next Empty Slot**（或 **Quick Insert → Save to Slot NN**）。
3. 打开 **Settings → Shortcuts**，搜 “Quick Insert”，给 `Slot 01` 绑一个键 —— `Ctrl+Alt+1` 就很好。
4. 在任意轨道按这个键：东西落进这条轨道的链 —— 乐器在链首，效果器在链尾。不用浏览器、不用设备面板、不用鼠标。

## 截图

面板——八个槽位都填好了，每格显示里面是什么：

![Bitwig 里的 Quick Insert 面板，八个槽位已填满](docs/panel.png)

从 Bitwig 浏览器存槽——右键任何东西，然后 **Quick Insert → Save to Slot NN** 或
**Add to Next Empty Slot**：

<img src="docs/menu.png" width="300" alt="Bitwig 浏览器右键菜单里的 Quick Insert 子菜单与 Save to Slot 条目">

设置页——所有开关与三个鼠标手势：

<img src="docs/settings.png" width="620" alt="Quick Insert 设置：显示槽位数、每行几格、文字大小、插到选中设备之后，以及三个鼠标手势">

每个格子右上角显示它跟随的键或 MIDI 控制，`map…` 表示正在等待学习：

<img src="docs/panel-map.png" width="900" alt="Quick Insert 面板：十六个槽位，每格显示编号、内容以及它跟随的键或 MIDI 控制">

## 说明

### 安装

1. 先装 [Patchbay](https://github.com/shaboogen-dev/Patchbay) **0.36.0-dev.13** 或更新版本（开源，
   MIT；它只在启动时把 mod 载入内存，不改 Bitwig 本体）。
2. 下载 [quick-insert-slots-0.11.4.zip](https://github.com/PureWOODs/quick-insert-slots/raw/main/dist/quick-insert-slots-0.11.4.zip)
   （49 KB）。
3. 把 zip 拖进 Patchbay 窗口，或用它的导入按钮；导入后它会出现在 mods 列表里。
4. 从 Patchbay 启动 Bitwig（或之后自行启动）。想在 Patchbay Launcher 里收到更新，就在
   **Sources → Mods → + Add** 里加上 `PureWOODs/quick-insert-slots`。

### 存槽

在 Bitwig 浏览器里右键任何设备、预设或插件：

- `Add to Next Empty Slot` —— 存进第一个空槽；
- `Quick Insert ▸ Save to Slot NN` —— 自己指定槽位。

存的是浏览器项目背后的文件，所以浏览器关掉、条目被筛掉之后槽位照样能用。内置设备其实也是文件
（`…\Library\devices\*.bwdevice`），一样可以存。VST3 如果是 bundle 文件夹，存的是里面真正的模块
文件（`Contents\<arch>\<name>.vst3`），因为 Bitwig 打不开文件夹。

### 快捷键：主要用法

1. 先在浏览器里右键常用的插件/预设 → `Add to Next Empty Slot`（或 `Save to Slot NN`），把它们存好。
2. 打开 `Settings → Shortcuts`，搜 “Quick Insert”，把 `Slot 01` 绑成 `Ctrl+Alt+1`、`Slot 02` 绑成
   `Ctrl+Alt+2`，以此类推。
3. 之后在任何轨道、任何窗口焦点下按下这个键，插件就插进当前轨道（没有选中设备时插入第一条选中轨道
   的链；右键设备时插到那条链）。乐器落在链首，效果器落在链尾。

这样最常用的插件就是「一键到位」：换轨道、换工程、关了浏览器都不影响，键位在所有工程里通用。

菜单和快捷键列表里只显示编号（`Slot 01` 而不是 `Pro-Q 4`），因为 Bitwig 在启动时只读一次动作名；
面板格子始终实时显示槽里是什么，存完不用重启就更新。

### 另外三种用法

- **面板**：点格子。面板会撑满给它的空间，格子大小随面板大小和槽位数量变化。
- **设备右键菜单**：`Quick Insert ▸ Slot NN`，走 Bitwig 自己的拖放 —— 乐器落在链首，效果器落在链尾。
- **Commander**：搜 `Slot NN`。

### 绑定：键、pad 或旋钮（0.11.3 新增）

上面第二张截图里，01–05 号槽的右上角分别是 `map…`、`Ctrl+Q`、`R`、`D`、`E` —— 每个槽位可以跟随
**一个键盘键、一个 MIDI 音符或一个 CC**，绑好之后直接按就插入，不必再去 `Settings → Shortcuts`。
（那条路仍然保留：`Slot NN` 还是普通 action，可以继续用快捷键系统绑键，两种方式并存。）

1. **右键**格子，右上角显示 `map…` 开始等待（再右键一次取消）。
2. 按一下键、踩一下 pad、或转一下旋钮，右上角立刻显示它跟随的东西（`Ctrl+Q`、`note 36`、`cc 74`）。

- `Ctrl+右键`清空槽位；`Shift+右键`只解除绑定，槽位里存的东西还在。三个手势都能在设置里换成别的鼠标键
  （中键、Shift+中键、Ctrl+中键等）。
- 一个控制可以绑多个格子，一起触发（按槽位号从小到大）；关掉 `Trigger every slot bound to one control`
  就只触发编号最小的那个。
- MIDI 是在 Bitwig 把它交给输入端口之前读的，所以跟轨道是否 armed、输入怎么设、有没有控制器脚本都无关；
  音符按下算一次、CC 越过中点算一次，通道忽略 —— 一直按住 pad 或一直转旋钮不会连续触发。
- `Caps Lock` 打开时 Bitwig 把电脑键盘当 MIDI 键盘用，绑定的键此时自动让位，不打断演奏（可关）。
- 组合键（如 Ctrl+Q）也能学：按住修饰键再按主键即可，单独的修饰键不会被当成绑定。
- 详细规则见包内 README。

### 设置

`Settings → Mods → Quick Insert` 里的设置：

| 设置 | 作用 |
|---|---|
| Slots shown | 面板显示多少格：4、8、16、32、48、64。减少只是隐藏，内容与绑定都还在。 |
| Slots per row | 每行几格：`Auto` 按面板长宽自动算，或固定列数。 |
| Text size | 格子文字的缩放。 |
| Insert after the selected device | 打开后，效果器插到当前选中设备之后；乐器仍落在链首。关闭时效果器落链尾。 |
| Insert into all selected tracks | 打开后，插入会填满所有选中轨道（每条轨道一次插入，撤销逐个来）。右键设备仍只作用于那条链。 |
| Trigger every slot bound to one control | 一个控制绑了多个格子时：打开=全部触发（按槽位号从小到大），关掉=只触发编号最小的那个。 |
| Caps Lock disables key bindings | Caps Lock 让 Bitwig 把电脑键盘当 MIDI 键盘时，绑定的键让位给音符，不触发插入。 |
| Mouse button to map / to clear / to unmap | 三个鼠标手势：右键、Shift / Ctrl / Alt + 右键、中键、Shift / Ctrl + 中键。默认右键=绑定，Ctrl+右键=清空，Shift+右键=解除绑定。 |
| Show a notification | 插入成功或失败时弹一条提示。 |

### 清空

`Ctrl+右键`面板格子（0.11.3 的默认手势，可在设置里换），或在浏览器菜单里选 `Clear Slot NN`
（只有非空槽位才出现），立即生效。

### 槽位存在哪里

`%LOCALAPPDATA%\BML\mods\quick-insert-slots\settings.properties`，每个槽位两个键：

```properties
slot.4.path=C:/Program Files/Common Files/VST3/FabFilter/FabFilter Pro-Q 4.vst3
slot.4.path.alt=…           浏览器给的是外层 bundle 时才有
slot.4.name=Pro-Q 4         面板显示的名字
slots.count=8               显示多少格
insert.all.selected=false   插入所有选中轨道
notify.enabled=true         使用槽位时提示
# 鼠标手势与 MIDI 绑定的键也在这个文件里，键名见包内 README
```

改的时候先关掉 Bitwig，或者平时用浏览器存槽、设置页改其余项。

### 失败时

- 槽位没反应：背后的文件被移动或卸载了，提示会说 *is missing*，重新存一次即可。
- 出现 `LoadLibrary … Error code: 5` 或元数据错误：槽位指向了一个 `.vst3` 文件夹。这个版本读取时会
  自动修成 `Contents\<arch>\<name>.vst3`；如果还报错，说明槽位指向的是别的东西。
- 菜单里没有 `Slot NN`、快捷键列表里也搜不到：某个 framework 缺失或太旧，或 mod 没载入。BML 目录下
  `sessions\<时间>\bml.log` 会写原因。

### 限制

- 一次插入一条轨道（除非打开「插入所有选中轨道」）。
- 槽位不能拖动排序，换内容就是重新存一次。
- 面板是撑满而不是滚动：短面板里放 64 格会很小，少放几格或把面板拉高。

## 搜索关键词

Bitwig, Bitwig Studio, 快速插入, 插入槽, 设备槽, 预设, 快捷键, 音色, 设备链, Patchbay, BML mod, VST3, CLAP.

## 致谢

- **DeepSeek** —— 这个 mod 的代码、构建与打包脚本、发布流程和文档，都是在 DeepSeek 的编码 agent
  （DeepSeek Harness）协助下完成的：BML 混淆 API 的勘察、面板绘制、插入与存储逻辑、编译、离线
  `prepare-mod` 验证、zip 打包，以及这份 README。
- **[shaboogen-dev](https://github.com/shaboogen-dev)** —— [Patchbay / BML](https://github.com/shaboogen-dev/Patchbay)
  提供了这套 mod 框架（MIT），[Mods](https://github.com/shaboogen-dev/Mods) 里的现成 mod 是写这个 mod 时的参考。
