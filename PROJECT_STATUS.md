# Project Status
<!-- status-format: 1 -->
Updated: 2027-01-01
Summary: New mod with per-sound volume control, muffler blocks and a sound visualizer; all fourteen builds pass the server self test, and integrations are being added.
Spend: ElevenLabs sound effects (about 3,800 credits)

## Design
- [x] Design questions answered (w:2)
- [x] Design spec approved (w:2)

## Features
- [~] Per-sound mute and volume control, built on NeoForge 26.3, waiting for testing (w:4)
- [~] Muffler blocks, five tiers, server self test passes on NeoForge 26.3 (w:4)
- [~] Sound visualizer with customization, built on NeoForge 26.3, waiting for testing (w:5)
- [~] Effects tab: reverb and muffling by place, on NeoForge 26.3, waiting for testing (w:3)

## Compatibility and builds
- [x] Fourteen loader and version builds, server self test (w:5)
- [x] All fourteen clients start to the title screen (w:2)
- [~] BEI, JEI, REI and EMI pages built on all builds, not seen in game (w:2)
- [x] ModJS (w:3)
- [~] KubeJS helper script, not tried with KubeJS (w:2)
- [~] SMWTI and Jade readout built on all builds, not seen in game (w:2)

## Release
- [~] CI: build passes; release runs fail on GitHub plugin downloads (w:2)
- [x] GitHub prerelease 2026.12.1, fourteen jars built on this PC (w:1)
- [x] CurseForge upload of 2026.12.1, fourteen files as beta, awaiting review (w:2)
- [ ] Add the Barely Core dependency to the CurseForge files once Barely Core is approved (w:1)
- [x] Branding and CurseForge page text (w:2)
- [~] CurseForge project created, first release not uploaded (w:2)
- [x] Wiki written and deployed at itmecasey.com/wiki/barelyheard (w:2)

## Changes requested
- [~] Visualizer: an icon per sound action, read from the sound name, waiting for testing (w:2)
- [x] Ambient sounds: 68 biome sounds generated and marked good (w:2)
- [x] Modded biome matching and 8 extra sound sets, approved (w:2)
- [~] Ambient sounds in game: built on NeoForge 26.3, not yet heard in game (w:4)
- [x] Block sounds: 36 generated and approved (w:2)
- [~] Block sounds in game: built on NeoForge 26.3, not yet heard in game (w:3)

## 2026.12.2 fixes
- [x] Forge mixins registered, Forge HUD drawn, stand-in head crash fixed (w:4)
- [x] In-world client test passes on all 14 builds (scripts/clienttest.sh) (w:3)
- [x] 2026.12.2 released (w:1)
- [x] 2026.12.1 files archived on CurseForge (Casey, 2026-12-13) (w:1)

## 2026.12.3 checks (14 builds)
- [x] Mixin configuration error at startup and deprecated calls fixed (w:2)
- [x] Code review by an independent reviewer, findings fixed (w:1)
- [x] Jar check and server start with the log read, on 14 builds (w:1)
- [x] Client start and joining a server with the log read, on 14 builds (w:2)
- [x] Released as 2026.12.3 (w:1)

## 2027.1.1 — Minecraft 26.4 port (NeoForge, Forge, Fabric)
- [x] Scaffold `version-26.4`, `neoforge-26.4`, `forge-26.4`, and `fabric-26.4` at `2027.1.1` with `[26.4,26.5)` / `~26.4` ranges covering `26.4.1` (w:2)
- [x] Adapt to MC/NeoForge/Forge/Fabric 26.4 APIs (`BlockSoundSets`, `HolderGetter.Provider`, 4-arg `SoundEventListener`, 1-arg `Screen`/`Hud#extractRenderState`, `MENU_SCREEN` client registry, and `Blocks.LAVA`) (w:3)
- [x] All five `modflow` gates (`lint`, `review`, `server`, `client`, `join`) passed with 0 problems on `neoforge-26.4`, `forge-26.4`, and `fabric-26.4`; `modflow lint` passed on all 14 existing builds after the shared `Place.java` deprecation fix (w:3)
