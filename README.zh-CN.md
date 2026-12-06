# Device: Quick Insert Slots

[![release](https://img.shields.io/github/v/release/PureWOODs/quick-insert-slots?label=release)](https://github.com/PureWOODs/quick-insert-slots/releases/latest)
[![license](https://img.shields.io/github/license/PureWOODs/quick-insert-slots)](https://github.com/PureWOODs/quick-insert-slots/blob/main/LICENSE)
![Bitwig](https://img.shields.io/badge/Bitwig-6.1.4%20%E2%80%93%206.1.7%20%C2%B7%20Windows%20x64-1f6feb)

[English](README.md) · **中文**

把常用的 Bitwig 设备、预设、设备链和插件存到最多 64 个槽位。点击 **Quick Insert** 面板格子、从设备右键菜单
或 Commander 执行动作，也可以用键盘、MIDI 音符或 CC 触发。槽位与绑定在各工程间共享。

需要开源的 Bitwig Studio 模组加载器 [Patchbay](https://github.com/shaboogen-dev/Patchbay)。

## 快速开始

1. 将 [0.11.5 安装包](https://github.com/PureWOODs/quick-insert-slots/releases/download/v0.11.5/quick-insert-slots-0.11.5.zip)
   导入 Patchbay，再从 Patchbay 启动 Bitwig。
2. 在 Bitwig 浏览器里右键插件、设备或预设 → **Add to Next Empty Slot**（或 **Quick Insert → Save to Slot NN**）。
3. 打开 **Quick Insert** 面板，选中一条轨道，点一下已经存入内容的格子，确认可以插入。
4. 右键该格进入 `map…`，按下 **D**。格子显示 **D** 后，再按 D 即可插入。默认情况下，槽位映射优先于同键的 Bitwig 快捷键。

## 截图

面板——八个槽位都填好了，每格显示里面是什么：

![Bitwig 里的 Quick Insert 面板，八个槽位已填满](https://raw.githubusercontent.com/PureWOODs/quick-insert-slots/v0.11.5/docs/panel.png)

从 Bitwig 浏览器存槽——右键任何东西，然后 **Quick Insert → Save to Slot NN** 或
**Add to Next Empty Slot**：

<img src="https://raw.githubusercontent.com/PureWOODs/quick-insert-slots/v0.11.5/docs/menu.png" width="300" alt="Bitwig 浏览器右键菜单里的 Quick Insert 子菜单与 Save to Slot 条目">

设置页——所有开关与三个鼠标手势：

<img src="https://raw.githubusercontent.com/PureWOODs/quick-insert-slots/v0.11.5/docs/settings.png" width="620" alt="Quick Insert 设置：显示槽位数、每行几格、文字大小、插到选中设备之后，以及三个鼠标手势">

每个格子右上角显示它跟随的键或 MIDI 控制，`map…` 表示正在等待学习：

<img src="https://raw.githubusercontent.com/PureWOODs/quick-insert-slots/v0.11.5/docs/panel-map.png" width="900" alt="Quick Insert 面板：十六个槽位，每格显示编号、内容以及它跟随的键或 MIDI 控制">

## 说明

### 安装

1. 先装 [Patchbay](https://github.com/shaboogen-dev/Patchbay) **0.36.0-dev.13** 或更新版本（开源，
   MIT；它只在启动时把 mod 载入内存，不改 Bitwig 本体）。
2. 下载 [quick-insert-slots-0.11.5.zip](https://github.com/PureWOODs/quick-insert-slots/releases/download/v0.11.5/quick-insert-slots-0.11.5.zip)。
   [v0.11.5 发布页](https://github.com/PureWOODs/quick-insert-slots/releases/tag/v0.11.5) 也附有 SHA-256 校验和。
3. 把 zip 拖进 Patchbay 窗口，或用它的导入按钮；导入后它会出现在 mods 列表里。
4. 更新前退出 Bitwig，导入后从 Patchbay 启动。想在 Patchbay Launcher 里收到更新，就在
   **Sources → Mods → + Add** 里加上 `PureWOODs/quick-insert-slots`。

支持 Bitwig Studio **6.1.4–6.1.7，Windows x64**。启用 `action-menu-composition-framework`、
`panel-management-framework`、`preferences-composition-framework` 和 `notifications-framework`。
首次安装时可在面板布局的视图选择器里找到 **Quick Insert**。

### 存槽

在 Bitwig 浏览器里右键任何设备、预设或插件：

- `Add to Next Empty Slot` —— 存进第一个空槽；
- `Quick Insert ▸ Save to Slot NN` —— 自己指定槽位。

存的是浏览器项目背后的文件，所以浏览器关掉、条目被筛掉之后槽位照样能用。内置设备其实也是文件
（`…\Library\devices\*.bwdevice`），一样可以存。VST3 如果是 bundle 文件夹，存的是里面真正的模块
文件（`Contents\x86_64-win`）。

### 通过 Bitwig 设置绑定槽位

1. 先在浏览器里右键常用的插件/预设 → `Add to Next Empty Slot`（或 `Save to Slot NN`），把它们存好。
2. 打开 `Settings → Shortcuts`，搜 “Quick Insert”，把 `Slot 01` 绑成 `Ctrl+Alt+1`、`Slot 02` 绑成
   `Ctrl+Alt+2`，以此类推。
3. 选中轨道后按下这个键，插件就插进选中轨道（关闭多轨插入时使用第一条选中轨道
   的链；右键设备时插到那条链）。乐器落在链首，效果器落在链尾。

这样最常用的插件就是「一键到位」：换轨道、换工程、关了浏览器都不影响，键位在所有工程里通用。

菜单和快捷键列表里只显示编号（`Slot 01` 而不是 `Pro-Q 4`），因为 Bitwig 在启动时只读一次动作名；
面板格子始终实时显示槽里是什么，存完不用重启就更新。

### 另外三种用法

- **面板**：点格子。面板会撑满给它的空间，格子大小随面板大小和槽位数量变化。
- **设备右键菜单**：`Quick Insert ▸ Slot NN`，走 Bitwig 自己的拖放 —— 乐器落在链首，效果器落在链尾。
- **Commander**：搜 `Slot NN`。

### 面板 Map：键、pad 或旋钮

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
- 给槽位录入字母键时，默认应关闭 Caps Lock。**Mapped keys override Bitwig shortcuts** 控制绑定完成后
  是否拦截同键的 Bitwig 快捷键，默认启用；录入期间会拦截匹配的原快捷键。

### 设置

`Settings → Mods → Quick Insert` 里的设置：

| 设置 | 作用 |
|---|---|
| Slots shown | 面板显示多少格：4、8、16、32、48、64。减少只是隐藏，内容与绑定都还在。 |
| Slots per row | 每行几格：`Auto` 按面板长宽自动算，或固定列数。 |
| Text size | 格子文字的缩放。 |
| Insert after the selected device | 打开后，效果器插到当前选中设备之后；乐器仍落在链首。关闭时效果器落链尾。 |
| Insert into all selected tracks | 默认开启。每条选中轨道各插入一次，也各有一次撤销记录。右键设备仍只作用于该设备所在的链。 |
| Trigger every slot bound to one control | 一个控制绑了多个格子时：打开=全部触发（按槽位号从小到大），关掉=只触发编号最小的那个。 |
| Caps Lock disables key bindings | Caps Lock 让 Bitwig 把电脑键盘当 MIDI 键盘时，绑定的键让位给音符，不触发插入。 |
| Mapped keys override Bitwig shortcuts | 默认开启。通过面板 Map 绑定的键优先执行槽位操作。关闭后，同一个键可以同时触发槽位和 Bitwig 快捷键。 |
| Mouse button to map / to clear / to unmap | 三个鼠标手势：右键、Shift / Ctrl / Alt + 右键、中键、Shift / Ctrl + 中键。默认右键=绑定，Ctrl+右键=清空，Shift+右键=解除绑定。 |
| Show a notification | 显示插入成功等操作提示。文件缺失或插入失败时仍会报错。 |

### 清空

`Ctrl+右键`面板格子（0.11.3 的默认手势，可在设置里换），或在浏览器菜单里选 `Clear Slot NN`
（只有非空槽位才出现），立即生效。

### 槽位存在哪里

`%LOCALAPPDATA%\BML\mods\quick-insert-slots\settings.properties` 保存面板偏好、槽位内容和绑定。
用浏览器保存槽位内容，用面板手势绑定或解绑。当前源码可以读取旧包的设置，编辑后的槽位内容或绑定各保存为一条记录。

### 失败时

- 文件丢失或 Bitwig 拒绝加载时，Quick Insert 会提示原因并保留槽位。文件迁移或重新安装后，可以从浏览器重新保存。
- 槽位指向 `.vst3` 文件夹时，Quick Insert 会在 `Contents\x86_64-win` 下查找 Windows x64 模块。
- 菜单里没有 `Slot NN`、快捷键列表里也搜不到：某个 framework 缺失或太旧，或 mod 没载入。BML 目录下
  `sessions\<时间>\bml.log` 会写原因。

### 限制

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
