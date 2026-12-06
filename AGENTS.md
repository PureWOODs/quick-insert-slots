# AGENTS.md — working on quick-insert-slots

This repository is a **BML / Patchbay mod for Bitwig Studio**: a grid of slots that insert a saved
device, preset, chain or plug-in (VST3/CLAP) into a track, from a panel cell, the device menu, the
browser menu, a keyboard shortcut or a MIDI note/CC.

Read this file first, then `docs/status.md` (state, open items, pitfalls).

## What runs what

| File / folder | Role |
|---|---|
| `mod.json` | the manifest Patchbay reads: id, version, `built_against`, `targets`, `hooks`, `opens`, `requires`, `registrations`, `resources` |
| `quick-insert-slots/mod.json` | byte-identical copy; the Patchbay **Launcher** reads catalog metadata from this path |
| `actions.properties`, `panels.properties`, `preferences.properties` | descriptors; each points at a provider class in `helper.jar` |
| `src/com/bitwig/mods/quickinsert/` | the mod sources (8 classes, see below) |
| `resources/quick-insert.svg` | panel icon |
| `slots/README.txt` | placeholder folder that ships with the package |
| `build/` | build output (git-ignored) |
| `dist/` | the current installable zip + `SHA256SUMS.txt` |
| `docs/` | screenshots used by the READMEs |
| `scripts/` | build and packaging scripts (see below) |
| `README.md` / `README.zh-CN.md` | English (default) and Chinese docs |

Source classes:

- `QuickInsertHooks` — the single helper class declared in `mod.json` (`helper.class`). Hosts every
  hook bridge method named in `mod.json` `hooks[]` (`midiIn`, `keyboardIn`, `keyPress`,
  `keyShortcut`, `deviceSelected`) and hands input work to the GUI event thread.
- `Slots` — storage of the 64 slots in BML settings, name cleaning, module resolution
  (`.vst3` bundle → inner `.vst3` file), insertion, notices, panel-cache invalidation.
- `GridView` — the panel cell grid (custom widget: `extends dve implements drv`).
- `QuickInsertActions` — menu actions (device menu, browser menu) and their labels.
- `QuickInsertPanels` / `QuickInsertSettings` — panel registration and the settings page.
- `MidiBindings` — note/CC → slot bindings.
- `Gestures` — right-click / Ctrl+right-click / Shift+right-click mapping.

## Building

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File scripts\build.ps1
# or, to also produce dist\<id>-<version>.zip and validate it with Patchbay's own checker:
powershell.exe -NoProfile -ExecutionPolicy Bypass -File scripts\package.ps1
```

The build generates `@Hook` declarations from `mod.json` in a private scratch copy of the helper
source. Edit the manifest to change a hook. The chain is `modkit compile-jar`
→ `javac --release 21 -proc:none -encoding UTF-8 -implicit:none`
→ `modkit finish` (strips `@Hook` annotations, rewrites `bitwig.obf.*` to real names, writes
`hooks.json`) → `jar`.

**The source is written in Bitwig 6.1.4 obfuscated names**, so the whole chain needs a 6.1.4
`bitwig.jar`:

- `compile-jar` turns it into the compile classpath;
- `modkit finish` validates every hook target against it (`… is not in the Bitwig jar this mod is
  built against` otherwise).

On this machine both exist:

```powershell
$jar = 'D:\dhs\new1\modbuild\bw614\bitwig.jar'            # saved 6.1.4 jar
$cmp = 'D:\dhs\new1\modbuild\compile.jar'                 # compile jar made from it
... -File scripts\build.ps1 -BitwigJar $jar -CompileJar $cmp
```

`build.ps1` uses `-BitwigJar` for `finish` and defaults to that saved jar when it is present.
Pointing it at the installed 6.1.7 `bitwig.jar` makes `finish` fail with the error above — that is
expected, not a source bug. The built `helper.jar` runs on 6.1.7 through Patchbay's map packs.

## Environment (author's machine)

| Thing | Path / value |
|---|---|
| Bitwig Studio | `D:\Bitwig Studio` — **6.1.7 installed**, `bin\bitwig.jar` SHA256 `A5B30346…B3367` |
| Patchbay / BML | `C:\Users\Pure\AppData\Local\PatchbayLauncher\installs\BML-0.36.0-dev.17-windows` (loader 0.36.0-dev.17) |
| Frameworks required | action-menu `0.8.0-dev.1`, panel-management `0.2.0-dev.2`, preferences `1.0.0`, notifications `0.3.0-dev.1` |
| JDK | `D:\Java\jdk-25.0.2\bin` (javac 25, `--release 21` for the mod) |
| Build scratch | `D:\dhs\new1\modbuild\` (compile jars, older one-off scripts) |

## Verifying without starting Bitwig

```powershell
# stage the mod plus its four frameworks, then let the loader prepare them
& "<BML>\loader\prepare-mod.cmd" "D:\Bitwig Studio\bin" "<stage-dir>"
# success ends with: PREPARE_OK loader=… runtime_build=… Bitwig=… mods=<n> …
```

The standalone script prepares **every** folder in the stage dir, so never point it at the live
`mods\` folder (frameworks like `bte-theme-loader` fail there for lack of components). The Patchbay
window prepares only ticked mods.

`package.ps1` additionally runs Patchbay's own `dev.bitwigre.bml.ModInstaller.check` on the zip:

```
CHECK_OK quick-insert-slots 0.11.4
```

Use `package.ps1 -OutputZip build\verification\quick-insert-slots-0.11.4.zip` for a validation
package without replacing the release ZIP. `-Work` is a parent for a private temporary directory.

## Runtime testing

1. Copy `build\*` (and `README.md`) into `<BML>\mods\quick-insert-slots\`.
2. Start Bitwig **from Patchbay** (the Launcher's Start button, or `bml-ui.cmd`), not `launch-bitwig.cmd`.
3. The mod's log lines go to `%LOCALAPPDATA%\Bitwig Studio\BitwigStudio.log` (grep for
   `quick-insert-slots`, `SLOT_`, `MAP_`, `NOTICE_OFF`).

Bitwig locks `helper.jar` while running: stop Bitwig before replacing it.

## Rules that are not negotiable

- Never modify files inside the Bitwig installation. The mod hooks at runtime; the Patchbay loader
  does the injection.
- A hook must be declared in `mod.json` (`targets`/`hooks`/`opens`) — annotation alone does nothing.
- Exactly one helper class per mod.
- Every obfuscated Bitwig name in the source needs a comment saying what that name is.
- Actions, settings, panels, notifications must go through their frameworks; do not hook Bitwig's
  own menu/settings builders.
- Action ids are stored in users' shortcut files forever: `quick_insert_slots_*` must not be renamed.
- `mod.id` is permanent; a fork must use its own id.

## Releasing

1. Bump `mod.version` in **both** `mod.json` files.
2. `scripts\package.ps1` → `dist\quick-insert-slots-<version>.zip`, note the SHA256.
3. Update `dist/SHA256SUMS.txt`, the README download link (`…/releases/latest/download/…` style is
   not used here; the link names the version), and the in-package README.
4. Commit, tag `v<version>`, publish a GitHub release whose asset is named exactly
   `<id>-<version>.zip` (the Launcher's pattern is `(.+?)-(\d+\.\d+\.\d+(?:-[0-9A-Za-z.]+)?)\.zip`),
   attach `SHA256SUMS-<version>.txt` too, and keep the English + Chinese notes in the body.
5. Verify: `https://github.com/PureWOODs/quick-insert-slots/releases/expanded_assets/v<version>`
   must list the zip, and `raw.githubusercontent.com/…/HEAD/quick-insert-slots/mod.json` must report
   the same version.
