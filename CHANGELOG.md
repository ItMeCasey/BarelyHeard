# Changelog

## 2027.1.1

- Added Minecraft 26.4 support (NeoForge, Forge, and Fabric) with ranges covering 26.4.1.
- Adapted to MC 26.4 API changes: `BlockSoundSets`, `HolderGetter.Provider`, 4-arg `SoundEventListener`, 1-arg `Screen`/`Hud#extractRenderState`, and `MENU_SCREEN` client registries.
- Replaced deprecated `FluidTags.LAVA` check in `Place` with `Blocks.LAVA`.

## 2026.12.5

- Localized `EffectsScreen` labels and tooltips with translation keys (renamed air absorption tooltip to `gui.barelyheard.tip.air_absorption`).
- Reduced allocations in the occlusion 3D DDA loop (`BlockPos.MutableBlockPos`) and `Echo.apply(...)` (reused `SOURCE_POS` buffer).
- Re-probed HRTF in `Echo.apply(...)` when `!hrtfChecked` so toggling HRTF takes effect even when room values have not changed.

## 2026.12.4

- Spatial audio is now enabled by default (`effects.enabled = true`).
- Fixed: closing `SoundsScreen` now returns to the parent screen (Mods list / Sound Options), and NeoForge `1.21.1`/`26.x` register `IConfigScreenFactory`.
- Fixed: speed-of-sound delay hook now runs on `1.20.1` and `1.21.1` (`version-1/SoundEngineMixin`), and avoids missing `SoundSource.UI`.
- Fixed: toggling HRTF at runtime now takes effect properly and `hrtfChecked` is thread-safe (`volatile`).
- Fixed: reverb room rolloff, send detachment, wall/floor occlusion raycast, and attenuation curve improvements.

## 2026.12.3

- Fixed: the mod logged a mixin configuration error at startup.
- Replaced calls that Minecraft and the loaders have deprecated.

## 2026.12.2

- Fixed: on Forge 26.1.2, 26.2, 26.3 and 1.21.1, volume settings, muffler blocks and the visualizer did nothing.
- Fixed: the visualizer did not draw on Forge 1.20.1.
- Fixed: a crash when a creature's head was drawn for a creature that was not nearby.

## 2026.12.1

- First release, for Fabric, Forge and NeoForge on 1.21.1, 26.1.2, 26.2 and 26.3, and Fabric and Forge on 1.20.1.
- A volume slider for every sound, group and mod, from 0 to 200%.
- Muffler blocks in five tiers.
- A sound visualizer around the crosshair, with customization.
- Reverb and muffling by place, and optional biome and block sounds.
- Muffler pages in JEI, REI and EMI, a muffler readout in SMWTI and Jade, and ModJS and KubeJS scripting.
