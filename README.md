# Device: Quick Insert Slots

[![release](https://img.shields.io/github/v/release/PureWOODs/quick-insert-slots?label=release)](https://github.com/PureWOODs/quick-insert-slots/releases/latest)
[![license](https://img.shields.io/github/license/PureWOODs/quick-insert-slots)](https://github.com/PureWOODs/quick-insert-slots/blob/main/LICENSE)
![Bitwig](https://img.shields.io/badge/Bitwig-6.1.4%20%E2%80%93%206.1.7%20%C2%B7%20Windows%20x64-1f6feb)

**English** · [简体中文](README.zh-CN.md)

A Shortcut Buddy for Bitwig, built on the BML mod kit: a grid of slots, each holding something you
can insert into a track — a Bitwig device, a preset, a whole chain, or a plug-in. Insert it with a
click in the panel, a right-click in the device menu, a key you bind, or the Commander.

The point of it is speed on the keyboard: give your few most-used plug-ins, presets and chains a slot
each, bind each slot to a key in **Settings → Shortcuts**, and one key press puts that thing into the
track you are on — no browser, no mouse, no hunting through the device panel.

There is no Bitwig device to put on a track and nothing to route: the slots live in the mod, and the
panel is where you see them all.

> **This mod needs [Patchbay](https://github.com/shaboogen-dev/Patchbay)** — an open-source (MIT)
> third-party mod loader for Bitwig, not made by Bitwig. A mod is a folder that Patchbay loads into
> Bitwig when it starts; Bitwig's own installation is never modified. Without Patchbay this zip does
> nothing.

## Quick start

1. Install [Patchbay](https://github.com/shaboogen-dev/Patchbay) 0.36 or newer, import this zip, start Bitwig.
2. Right-click a plug-in, a device or a preset in Bitwig's browser → **Add to Next Empty Slot**
   (or **Quick Insert ▸ Save to Slot NN**).
3. **Settings → Shortcuts**, search "Quick Insert", and give `Slot 01` a key — `Ctrl+Alt+1` is a good one.
4. Press that key on any track: the thing lands in the track's chain — instruments at the top, effects
   at the end. No browser, no device panel, no mouse.

## Screenshots

The panel — eight slots filled, each showing what it holds:

![The Quick Insert panel with eight slots filled in Bitwig](docs/panel.png)

Saving from Bitwig's browser — right-click anything, then **Quick Insert → Save to Slot NN** or
**Add to Next Empty Slot**:

<img src="docs/menu.png" width="300" alt="Bitwig's browser context menu with Quick Insert submenu and Save to Slot entries">

The settings — every switch, and the three mouse gestures:

<img src="docs/settings.png" width="620" alt="Quick Insert settings: slots shown, slots per row, text size, insert after the selected device, and the three mouse-gesture choices">

Each cell says what it follows at its top right — `map…` means it is waiting for a key, a pad or a knob:

<img src="docs/panel-map.png" width="900" alt="The Quick Insert panel: sixteen slots, each cell showing its number, its contents and the key or MIDI control it follows">

## Requirements

- Bitwig Studio **6.1.4 – 6.1.7**, Windows x64. The build is made against 6.1.4; Patchbay's map
  packs translate it for newer 6.1.x builds, and it has been used on 6.1.4 and 6.1.7. macOS and Linux
  are untested.
- [Patchbay / BML](https://github.com/shaboogen-dev/Patchbay) **0.36.0-dev.13** or newer — the mod
  loader (open source, MIT).
- These frameworks, installed as mods next to this one:
  - `action-menu-composition-framework` **0.7.0-dev.3** or newer
  - `panel-management-framework` **0.1.0-dev.3** or newer
  - `preferences-composition-framework` **1.0.0** or newer
  - `notifications-framework` **0.3.0-dev.1** or newer
  - (Panel management needs the Settings framework too, so both have to be present. The
    notifications framework is what shows "inserted" and "could not insert".)

## Download and install

**Download [`quick-insert-slots-0.11.4.zip`](https://github.com/PureWOODs/quick-insert-slots/raw/main/dist/quick-insert-slots-0.11.4.zip)**
(direct download, 49 KB). It is also attached to the
[latest release](https://github.com/PureWOODs/quick-insert-slots/releases/latest) under *Assets*.

1. Install [Patchbay / BML](https://github.com/shaboogen-dev/Patchbay) 0.36 or newer, and start it
   once so its mods folder exists.
2. **Import the zip in Patchbay**: drag it onto the Patchbay window, or use its import button. It
   checks the package, copies it into `mods\quick-insert-slots`, and lists it among the mods.
3. **Load Bitwig** from Patchbay, or start Bitwig again: the mod is there from the next run on.

To get updates from inside Patchbay Launcher, add this repository as a source once: **Sources →
Mods → + Add → `PureWOODs/quick-insert-slots` → Check**. The mod then appears under *Mods* with its
available version, and *Update* when a newer release is published.

The four frameworks under *Requirements* ship with Patchbay. If one is missing or older than listed,
Patchbay refuses to load this mod and says which.

Then open Settings → **Mods** → **Quick Insert**:

| Option | What it does |
|---|---|
| Slots shown | 4, 8, 16, 32, 48 or 64 cells. Hiding is not deleting: contents and bindings stay. |
| Slots per row | `Auto`, or a fixed number of columns. |
| Text size | Cell text scale. |
| Insert after the selected device | Effects go right behind the device the track has selected; instruments still land at the top of the chain. |
| Insert into all selected tracks | Every selected track is filled, one insertion each — undo takes them back one at a time. |
| Trigger every slot bound to one control | One note or knob fires every cell bound to it, in slot order; off = only the lowest-numbered one. |
| Caps Lock disables key bindings | With Caps Lock on, Bitwig uses the computer keyboard as a MIDI keyboard, so bound keys play notes instead of inserting. |
| Mouse button to map / to clear / to unmap | The three gestures: right-click, Shift / Ctrl / Alt + right-click, middle-click, Shift / Ctrl + middle-click. |
| Show a notification | Say so when a slot is used. |

The panel itself is offered as **Quick Insert** by whichever panel layout mod you use (Framework:
Panels, or Panel: Streamlined Views with its view switcher).

<details>
<summary>Installing without Patchbay</summary>

Unzip the release zip so that `mods\quick-insert-slots\mod.json` exists next to the frameworks, then
start Bitwig. That is what Patchbay does for you, minus the version checks.
</details>

## Filling a slot

Right-click anything in Bitwig's browser — a device, a preset, a plug-in, a sample — and pick
**Add to Next Empty Slot**, or **Quick Insert ▸ Save to Slot NN** to choose the slot yourself. What gets stored is the file
behind the browser item, so the slot keeps working when the browser is closed or the item is filtered
away.

Two things worth knowing:

- **Built-in Bitwig devices are files too** (`…\Library\devices\*.bwdevice`), so they can sit in a
  slot like anything else.
- **A VST3 that is a bundle folder is stored by its module**, not by the folder: Bitwig cannot load
  a folder, and asking it to gives *could not read metadata … LoadLibrary … Error code: 5*. This mod
  picks `Contents\<arch>\<name>.vst3` on its own.

## Using a slot

| Where | What it does |
|---|---|
| The **Quick Insert** panel | Click a cell. The panel fills the space it is given, so cells grow and shrink with its size and with the number of slots. |
| Right-click a **device** | `Quick Insert ▸ Slot NN` — inserts through Bitwig's own drop: an instrument at the top of the chain, an effect at the end. |
| **Settings → Shortcuts** | Bind any `Slot NN` to a key. A slot is named by its number alone — Bitwig reads an action name once, at launch, so a name in a menu would be the one the slot had at the start. The panel shows what is in each slot, live. Without a device in context the slot goes into the selected tracks (see below). |
| The **Commander** | Search `Slot NN`. |

How many slots a menu shows follows the setting, live: it is asked for each time Bitwig opens a menu,
so changing it needs no restart. Every slot keeps its settings and its key whatever number is on
show, so fewer slots now means the rest come back unchanged.

### Where a slot goes

Everything goes through Bitwig's own drop: an instrument lands at the top of the chain, an effect at
the end of it, and a chain or preset is merged the way dropping it on the device panel merges it.
**Insert after the selected device** (off by default) moves that end of the chain: an effect then
goes right behind the device the track has selected, while an instrument still starts the chain.
Placing an effect yourself, right after the device the track has selected, was built and then
dropped again: Bitwig's own choice kept beating it, and an index taken from a selected device could
put an instrument among the effects.

**Which track it goes into.** A click in the panel, a key, or the Commander without a device in
context fills the first selected track with a device chain. Turn on **Settings → Mods → Quick
Insert → Insert into all selected tracks** and it fills every selected track instead — one click for
a whole selection of tracks. Each track is its own insertion, so Bitwig's undo takes them back one
at a time. Right-clicking a device always means that device's own chain, whatever the setting says.

**What the notice says.** Nothing is reported until Bitwig has actually taken the drop: the
insertion reports its own outcome, so a plug-in that fails to load (a licence prompt, a missing
dependency) says *could not insert …* instead of a "inserted" that never happened. The report is
the insertion's own listener — `lBQ`, not the bare `oRV` the method's signature suggests: Bitwig
casts the listener it is given to `lBQ` inside, and a plain `oRV` throws there and nothing is
inserted. Turn the notices off under **Settings → Mods → Quick Insert → Show a notice when a slot
is used**; the mod log keeps every line either way.

### Clearing a slot

A slot is emptied where it is: **Ctrl+right-click on its cell** (the 0.11.3 default; the gesture is a
setting), or **Clear Slot NN** in the browser's Quick Insert menu (that entry only appears for a slot
with something in it). Both take effect at once, without a restart. Lowering **Slots on show** hides
the extra slots instead of emptying them: their settings, their keys and their content stay, and they
come back unchanged.

### A note, a key or a knob

Since 0.11.3 a slot can follow a key, a MIDI note or a control change instead of a Bitwig shortcut.
The panel screenshot above shows it: `map…` is waiting, `Ctrl+Q`, `R`, `D`, `E` are what those cells
follow.

1. **Right-click** a cell — its top right says *map…* and it waits (right-click again to stop).
2. Press the key, play the note or move the knob; the corner then shows what it follows
   (`Ctrl+Q`, `note 36`, `cc 74`).

**Ctrl+right-click** empties the slot, **Shift+right-click** only takes the binding away, and the
three gestures are settings of their own (*Mouse button to map / to clear / to unmap*). One control
can be bound to several cells, and *Trigger every slot bound to one control* decides whether they all
fire. Messages are read where Bitwig hands them to the input port, so track arming, input routing and
controller scripts do not matter; a note counts once per press and a control change once per crossing
of the midpoint. With **Caps Lock** on, Bitwig uses the computer keyboard as a MIDI keyboard, so bound
keys stand aside then. The shortcut system still works as before — `Slot NN` are ordinary actions you
can bind in Settings → Shortcuts — the two ways live side by side. The in-package README has the full
rules.

### Sharing a key with another action

Bitwig refuses to bind a key that another action already uses. [Shortcuts: Share a
Key](https://github.com/shaboogen-dev/Mods) adds an **Add** button to the shortcut dialog for that:
it puts the key on one more action, and Bitwig then runs all of them, starting at whatever has the
focus. This mod needs nothing for that — its actions are ordinary actions, so Share a Key puts a slot
on a key you already use.

## Where the slots are stored

`%LOCALAPPDATA%\BML\mods\quick-insert-slots\settings.properties`, two keys per slot plus the
settings:

```properties
slot.4.path=C:/Program Files/Common Files/VST3/FabFilter/FabFilter Pro-Q 4.vst3
slot.4.path.alt=…             only when the browser named a bundle around the module
slot.4.name=Pro-Q 4           what the panel calls it
slots.count=8                 how many slots are on show
insert.all.selected=false     fill every selected track
notify.enabled=true           say so when a slot is used
# mouse-gesture and MIDI-binding keys live here too; the package README lists them
```

Edit it with Bitwig closed, or set slots from the browser and the rest from Settings.

## When something does not work

- **Nothing in the menus, no `Slot NN` in Shortcuts** — one of the frameworks is missing or too old,
  or the mod did not load. The loader's log says why: `sessions\<time>\bml.log` in the BML folder.
- **An error box about metadata or `LoadLibrary … Error code: 5`** — a slot points at a `.vst3`
  folder. This version repairs that on read; if you still see it, the slot points at something else
  that Bitwig cannot open.
- **A slot does nothing** — the file behind it moved or was uninstalled. A toast names the slot
  and says *is missing*; re-save it from the browser. When Bitwig refuses what the slot holds, the
  toast says so too, and the panel keeps showing the file name.

## Limits

- One target track: the first selected track (or the chain of the device the menu was opened on).
- No drag and drop reordering of slots; re-save into a slot to change it.
- The panel fills its space rather than scrolling: with 64 slots in a short panel the cells get
  small. Use fewer slots on show, or give the panel more height.

## Keywords

Bitwig, Bitwig Studio, quick insert, quick-insert-slots, device slot, preset slot, chain slot,
hotkey, keyboard shortcut, Patchbay, BML mod, VST3, CLAP.

## Credits

- **DeepSeek** — the code, the build and packaging scripts, the release process and this README were
  written with DeepSeek's coding agent (DeepSeek Harness): mapping Bitwig's obfuscated BML API, the
  panel drawing, the insertion and storage logic, compiling, offline `prepare-mod` checks, packaging
  the zip, and this README.
- **[shaboogen-dev](https://github.com/shaboogen-dev)** — [Patchbay / BML](https://github.com/shaboogen-dev/Patchbay)
  is the mod framework this is built on (MIT), and the mods in
  [Mods](https://github.com/shaboogen-dev/Mods) were the reference while writing it.
