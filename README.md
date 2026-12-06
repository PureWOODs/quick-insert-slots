# Device: Quick Insert Slots

[![release](https://img.shields.io/github/v/release/PureWOODs/quick-insert-slots?label=release)](https://github.com/PureWOODs/quick-insert-slots/releases/latest)
[![license](https://img.shields.io/github/license/PureWOODs/quick-insert-slots)](https://github.com/PureWOODs/quick-insert-slots/blob/main/LICENSE)
![Bitwig](https://img.shields.io/badge/Bitwig-6.1.4%20%E2%80%93%206.1.7%20%C2%B7%20Windows%20x64-1f6feb)

**English** · [简体中文](README.zh-CN.md)

Save up to 64 Bitwig devices, presets, device chains, or plug-ins for quick insertion. Click a
slot in the **Quick Insert** panel, run its action from the device menu or Commander, or trigger
it with a keyboard key, MIDI note, or CC. Slots and mappings are shared across projects.

Requires [Patchbay](https://github.com/shaboogen-dev/Patchbay), an open-source mod loader for
Bitwig Studio.

## Quick start

1. Import the [0.11.5 ZIP](https://github.com/PureWOODs/quick-insert-slots/releases/download/v0.11.5/quick-insert-slots-0.11.5.zip)
   into Patchbay and launch Bitwig from Patchbay.
2. Right-click a plug-in, a device or a preset in Bitwig's browser → **Add to Next Empty Slot**
   (or **Quick Insert ▸ Save to Slot NN**).
3. Open the **Quick Insert** panel, select a track, and click the filled cell to try it.
4. Right-click that cell to enter `map…`, then press a key such as **D**. Once the cell shows **D**,
   press it again to insert. By default, Quick Insert takes priority over the Bitwig shortcut on that key.

## Screenshots

The panel — eight slots filled, each showing what it holds:

![The Quick Insert panel with eight slots filled in Bitwig](https://raw.githubusercontent.com/PureWOODs/quick-insert-slots/v0.11.5/docs/panel.png)

Saving from Bitwig's browser — right-click anything, then **Quick Insert → Save to Slot NN** or
**Add to Next Empty Slot**:

<img src="https://raw.githubusercontent.com/PureWOODs/quick-insert-slots/v0.11.5/docs/menu.png" width="300" alt="Bitwig's browser context menu with Quick Insert submenu and Save to Slot entries">

The settings — every switch, and the three mouse gestures:

<img src="https://raw.githubusercontent.com/PureWOODs/quick-insert-slots/v0.11.5/docs/settings.png" width="620" alt="Quick Insert settings: slots shown, slots per row, text size, insert after the selected device, and the three mouse-gesture choices">

Each cell says what it follows at its top right — `map…` means it is waiting for a key, a pad or a knob:

<img src="https://raw.githubusercontent.com/PureWOODs/quick-insert-slots/v0.11.5/docs/panel-map.png" width="900" alt="The Quick Insert panel: sixteen slots, each cell showing its number, its contents and the key or MIDI control it follows">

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

**Download [`quick-insert-slots-0.11.5.zip`](https://github.com/PureWOODs/quick-insert-slots/releases/download/v0.11.5/quick-insert-slots-0.11.5.zip)**.
The release page also includes a SHA-256 checksum. [Release v0.11.5](https://github.com/PureWOODs/quick-insert-slots/releases/tag/v0.11.5)

1. Install [Patchbay / BML](https://github.com/shaboogen-dev/Patchbay) 0.36 or newer, and start it
   once so its mods folder exists.
2. **Import the zip in Patchbay**: drag it onto the Patchbay window, or use its import button. It
   checks the package, copies it into `mods\quick-insert-slots`, and lists it among the mods.
3. Close Bitwig before updating an existing install. Launch Bitwig from Patchbay after import.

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
| Insert into all selected tracks | On by default. Each selected track gets its own insertion and undo step. |
| Trigger every slot bound to one control | Run all matching slots in slot order. Turn it off to run only the lowest-numbered match. |
| Caps Lock disables key bindings | With Caps Lock on, Bitwig uses the computer keyboard as a MIDI keyboard, so bound keys play notes instead of inserting. |
| Mapped keys override Bitwig shortcuts | On by default. A keyboard key mapped from a panel cell takes priority over Bitwig shortcuts on the same key. Turn off to let both run. |
| Mouse button to map / to clear / to unmap | The three gestures: right-click, Shift / Ctrl / Alt + right-click, middle-click, Shift / Ctrl + middle-click. |
| Show a notification | Say so when a slot is used. |

The panel itself is offered as **Quick Insert** by whichever panel layout mod you use (Framework:
Panels, or Panel: Streamlined Views with its view switcher).

## Filling a slot

Right-click a device, preset, chain or plug-in in Bitwig's browser and pick
**Add to Next Empty Slot**, or **Quick Insert ▸ Save to Slot NN** to choose the slot yourself. What gets stored is the file
behind the browser item, so the slot keeps working when the browser is closed or the item is filtered
away.

Two things worth knowing:

- **Built-in Bitwig devices are files too** (`…\Library\devices\*.bwdevice`), so they can sit in a
  slot like anything else.
- **A VST3 that is a bundle folder is stored by its module**, not by the folder: Bitwig cannot load
  a folder, and asking it to gives *could not read metadata … LoadLibrary … Error code: 5*. This mod
  looks under `Contents\x86_64-win`.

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

Quick Insert uses Bitwig's device insertion rules. **Insert after the selected device** is on by
default and asks Bitwig to insert after the selected device when that placement is valid.

**Track selection.** Panel clicks and keyboard triggers insert into selected tracks with device
chains. Turn off **Insert into all selected tracks** to use only the first eligible track.
The device context menu targets the chain of the device you right-clicked.

**Notifications.** With **Show a notification** enabled, success is reported after Bitwig
completes insertion. A missing file or a failed insertion still shows an error.

### Clearing a slot

A slot is emptied where it is: **Ctrl+right-click on its cell** (the 0.11.3 default; the gesture is a
setting), or **Clear Slot NN** in the browser's Quick Insert menu (that entry only appears for a slot
with something in it). Both take effect at once, without a restart. Lowering **Slots on show** hides
the extra slots instead of emptying them: their settings, their keys and their content stay, and they
come back unchanged.

### A note, a key or a knob

Panel Map binds a keyboard key, a MIDI note, or a MIDI control change directly to a slot.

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
can bind in **Settings → Shortcuts**. When **Mapped keys override Bitwig shortcuts** is on
(the default), a key learned through Map triggers the slot and suppresses the matching Bitwig
shortcut. Turn it off to let both run. For a keyboard mapping, leave Caps Lock off while learning
unless you have disabled Caps Lock pass-through.

### Sharing a key with another action

Bitwig refuses to bind a key that another action already uses. [Shortcuts: Share a
Key](https://github.com/shaboogen-dev/Mods) adds an **Add** button to the shortcut dialog for that:
it puts the key on one more action, and Bitwig then runs all of them, starting at whatever has the
focus. This mod needs nothing for that — its actions are ordinary actions, so Share a Key puts a slot
on a key you already use.

## Where the slots are stored

`%LOCALAPPDATA%\BML\mods\quick-insert-slots\settings.properties` holds the panel preferences,
slot content and mapped controls. Set slot content from the browser and use panel gestures to
map or unmap controls. The current source reads settings from older packages and saves each
edited slot or control as a single record.

## When something does not work

- **Nothing in the menus, no `Slot NN` in Shortcuts** — one of the frameworks is missing or too old,
  or the mod did not load. The loader's log says why: `sessions\<time>\bml.log` in the BML folder.
- **An error box about metadata or `LoadLibrary … Error code: 5`** — a slot points at a `.vst3`
  folder. Quick Insert looks for its Windows x64 module under `Contents\x86_64-win`.
- **A file is missing or Bitwig refuses to load it** — Quick Insert reports the error and keeps
  the saved slot. Re-save the item from the browser if it moved or was reinstalled.

## Limits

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
