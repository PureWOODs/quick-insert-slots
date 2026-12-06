# Status and handover notes

Last updated: 2026-12-06.

## Where the project stands

- Published version: **0.11.5** (GitHub release `v0.11.5`, assets `quick-insert-slots-0.11.5.zip`
  59,819 B, SHA256 `1a20068f46280b9f422098d36eedb09c73228f7a6cb4cffa9473b7d6fa78eb5b`, and
  `SHA256SUMS-0.11.5.txt`).
- The mod runs on Bitwig **6.1.4 – 6.1.7 Windows x64** (built against 6.1.4; Patchbay's maps carry
  it forward). macOS and Linux are untested.
- Needs Patchbay/BML 0.36.0-dev.13 or newer plus the four frameworks listed in `AGENTS.md`.

## What the mod does (short)

Up to 64 slots; each slot remembers a device/preset/chain/plug-in file. Insert it by clicking a
panel cell, from the device menu (`Quick Insert ▸ Slot NN`), from the browser menu (`Save to Slot
NN` / `Add to Next Empty Slot` / `Clear Slot NN`), from a keyboard shortcut, or from a MIDI note/CC
bound with a right-click (`map…`). Effects can optionally go right after the selected device;
insertion can target all selected tracks; notices are optional.

Settings value ids (BML preferences, section `quick_insert`): `quick_insert_slots_shown`,
`quick_insert_row`, `quick_insert_zoom`, `quick_insert_place`,
`quick_insert_insert_all_selected`, `quick_insert_every_bound`, `quick_insert_caps_aside`, `quick_insert_key_priority`,
`quick_insert_learn`, `quick_insert_clear`, `quick_insert_forget`,
`quick_insert_notify`.

The post-audit source stores slot content and bindings as `slot.<n>.content` and `slot.<n>.control`
records in the mod's BML settings. Each record takes precedence over the legacy keys on first
edit, including explicit empty records. The old keys stay on disk for rollback. Reinstalling
0.11.4 reads the legacy values, including any values changed or cleared in the newer source.
The BML 0.36 settings API returns no write result. The mod verifies the record in the BML
settings file before reporting success, using the loader's settings file field to locate it.

## History worth knowing

- `0.1.x` — plain quick-insert slots (actions only, then panel grid).
- `0.11.3` — MIDI learn (note/CC), three mouse gestures, panel title with layout, `QuickInsertHooks`
  helper with five hooks.
- `0.11.4` — documentation only: the full README ships inside the zip; READMEs split into
  `README.md` (English, default) and `README.zh-CN.md`.
- `0.11.5` — fixes panel clicks and keyboard Map learning, adds a default-on shortcut priority
  setting, and improves slot persistence and input routing. Both READMEs now walk through panel Map.

**Repository caveat:** until 2026-12-06 the committed `src/` was still the 0.1.4-era five files, so
the repo could not rebuild the released jar. The sources were synced in the handover commit and the
build was verified from a clean clone (see below).

## Open items

1. **Patchbay Launcher community list** — `arius77R/bitwig-mods-list` (`sources.json`) still does not
   list `PureWOODs/quick-insert-slots`, so other users have to add the source by hand. A PR there is
   an owner decision; the entry shape is
   `{ "group": "mods", "repo": "PureWOODs/quick-insert-slots", "note": "…" }`.
2. **macOS / Linux** — never tested; the manifest declares `windows`/`x64`. Supporting them means
   testing the hooks against those jars.
3. **Leftover tag** `v0.1.4` on GitHub (its release was deleted without the tag).
4. **Per-slot management in the settings page** was built and then removed at the author's request;
   do not re-add without asking.
5. Nothing else is known to be pending. `package.ps1` copies `README.md` **and** `README.zh-CN.md`
   into the package itself, so the in-package docs never need hand-editing.

## Pitfalls already paid for

- `j2e.MRY(...)` is declared with `com.bitwig.base.async.oRV` but **casts the listener to
  `com.bitwig.base.async.lBQ`**; passing an anonymous `oRV` throws
  `ClassCastException: … Slots$1 cannot be cast to … lBQ` and nothing is inserted. Implement `lBQ`
  (`taskCompleted()`, `cfM(Exception)`).
- A custom panel widget must call `super` from every gesture callback it overrides
  (`cfM(dJI release)` → `super.cfM(release)`, `FzB()` → `super.FzB()`), otherwise the mouse gesture
  never ends and the cell looks dead.
- `Set-Content -Encoding UTF8` writes a BOM in PowerShell 5.1 → javac `illegal character '\ufeff'`
  and JSON `Expected JSON value at offset 0`. Write UTF-8 without BOM.
- `Compress-Archive` writes backslashes → Patchbay rejects the zip (`it has an unsafe path`). Use
  `scripts/ZipDir.java`.
- A map pack's `map.json` `id` must equal its folder name (`Invalid map package schema/identity`).
- Passing non-ASCII through a PowerShell here-string into python mangles `→ · …` into U+FFFD; write
  files with python directly or use `\u` escapes.
- `mod.version` lives at `mod.json` → `mod`, not at the top level.
- Bitwig caches action names at registration: renaming an action at runtime does not update the menu
  (the reflection attempt was removed).
- Bitwig locks `helper.jar` while it runs.
- Executing anything from a **CRLF worktree** changes the package bytes: a Windows checkout with
  `core.autocrlf=true` rewrites all text files. Measured effect on this package: 51,472 B from a CRLF
  worktree vs 51,350 B from an LF one, and a different checksum. `.gitattributes` now pins
  `* text=auto eol=lf`; an older checkout needs `git rm --cached -r . ; git reset --hard` (or a
  re-clone) before packaging.
- The Launcher's anonymous GitHub API quota is 60 requests/hour per IP; a shared proxy exhausts it and
  the UI then says "Couldn't check for updates."
- While Bitwig runs it holds `helper.jar` and the frameworks' jars open. javac then prints
  `AccessDeniedException` on the *framework* jars and `bml-control.jar` while closing them; the
  compile, `modkit finish` and the package check still succeed. Stop Bitwig for a silent build.

## Published 0.11.5 verification record

- Built against 6.1.4, checked with `CHECK_OK quick-insert-slots 0.11.5`, and prepared with BML
  0.36.0-dev.17 for Bitwig 6.1.7 alongside the four required frameworks.
- The author tested the release's keyboard fix on 6.1.7. Map learned D; pressing D again inserted
  the plug-in and suppressed the original Bitwig shortcut.

## Published 0.11.4 verification record

Verified on 2026-12-06 from a **clean clone** of this repository, using the saved 6.1.4 jar
`D:\dhs\new1\modbuild\bw614\bitwig.jar` (SHA256 `f4c3eb32…661719`) and the compile jar made from it:

- `scripts\build.ps1` → `MODKIT_FINISH_OK hooks=5 non_public=5 classes_rewritten=8`, `helper.jar`
  39,273 B. The jar holds 20 entries — 14 `.class` files plus `META-INF/MANIFEST.MF` and directory
  entries — and all 14 class files are **byte-identical** to the `helper.jar` shipped in 0.11.4.
- `scripts\package.ps1` → `ZIP_OK`, then Patchbay's own checker: `CHECK_OK quick-insert-slots 0.11.4`.
- `loader\prepare-mod.cmd <bitwigBin> <stage>` for the mod plus its four frameworks →
  `PREPARE_OK loader=0.36.0-dev.17 runtime_build=windows-6.1.7 Bitwig=6.1.7 mods=5 transforms=63
  replacement_classes=54`.
- Runtime: 0.11.4 installed and used by the author on Bitwig 6.1.7; panel, menus, key bindings,
  MIDI bindings and notices were exercised by hand.

Size note: the published 0.11.4 zip is 49,887 B and carries one combined 22,691 B README. A package
made from an LF clone today is **~51.35–51.40 KB** (measured 51,350 / 51,370 on two runs) because it
carries both docs — `README.md` 14,768 B plus `README.zh-CN.md` 10,741 B = 25,509 B instead of
22,691 B. That is expected.

The package is **not bit-reproducible**: `jar` stamps entry times and the copied docs get the current
mtime, so two runs differ by a few tens of bytes and produce different SHA256 values. What *is*
reproducible is the compiled content — the 14 class files inside `helper.jar` are byte-identical to
the shipped 0.11.4 jar. Record each release's checksum from the run that produced the uploaded file.
A CRLF worktree adds another ~120 B on top (see the pitfall above).
