# Barely Heard: design

Status: approved by Casey on 2026-12-12.

## 1. What it is

Per-sound volume control, muffler blocks and an on-screen sound visualizer.

| | |
|---|---|
| Mod id / package | `barelyheard` / `com.itmecasey.barelyheard` |
| Builds | Fabric, Forge and NeoForge on 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3 (fifteen); 26.4 once BarelyCore has it |
| Layout | one Gradle build and jar per `<loader>-<mc>`, as in BarelyCore |
| Requires | Barely Core; Fabric API on Fabric |
| Side | Volume control and visualizer work client-only on any server; muffler blocks need the mod on the server |
| License / version | MIT / `YYYY.M.increment` |

## 2. Volume control

- 0-200% sliders for a single sound id (any mod's), and for groups: a whole mod, or a family such as all villager sounds.
- Search, and a heard-recently list so a sound can be muted without knowing its name.
- When a sound, its family and its mod all have sliders, the lowest of the set ones wins; vanilla category sliders still apply.
- Above 100% only makes a difference for sounds that play below full volume.
- One global set of settings. No profiles, no per-server overrides.
- Opened by a keybind or a button on Music & Sounds; a mute-last-sound key (undo from the recent list).

## 3. Muffler Blocks

| Tier | 1 | 2 | 3 | 4 | 5 |
|---|---|---|---|---|---|
| Radius (blocks) | 4 | 8 | 16 | 32 | 64 |

- Applies while the **listener** is inside the radius (a cube extending that many blocks each way from the block), to everything heard, music included, menu clicks excluded.
- One volume slider per block, silent to 100% on every tier, 25% when placed. Anyone who can open the block can change it.
- Overlapping mufflers do not stack: the quietest wins, then the player's own sliders multiply on top.
- Redstone control and a range outline toggle.
- Look: a padded acoustic block, dark foam panels with a trim color per tier.
- Recipes: tier 1 is wool around a note block; tiers 2-5 surround the previous tier with iron, gold, diamond, netherite.
- The client reads the mufflers in its loaded chunks, so the mod sends no packets of its own; tier V needs a render distance
  of at least 5 chunks to reach its full range. Sounds already playing change volume on entering or leaving.
- No client-side zones on servers without the mod.

## 4. Visualizer

- One style: a ring around the crosshair with markers pointing toward each sound, fading out.
- Shows every positioned sound the client plays, walls or not. No server restriction.
- Each toggleable: type icon and color, distance, height (above or below), sound name.
- Customization: position, ring radius, icon size, opacity, duration; color and on/off per sound type;
  per-sound always show, never show or recolor; minimum volume and maximum range.
- Sounds silenced by the player or a muffler still show by default; a setting hides them.
- Music and interface sounds have no direction and get no marker.
- Off on first install, with a toggle key.
- Same type from the same direction merges into one marker with a count; adjustable maximum, nearest first.
- The player's own sounds are hidden by default.
- Original icons.

## 5. Effects by place

Added by Casey on 2026-12-12. Reverb and muffling that follow where the listener is: room, padded room, hall, cave, cavern,
deep dark, ravine, mountains, forest, snow, powder snow, Nether, End, underwater, lava. Open air has none. Off on first
install; one strength slider; each place can be turned off. Music and interface sounds are never changed. Client only, so it
works on any server.

## 6. Ambient sounds

Added by Casey on 2026-12-12. Original sounds (ElevenLabs), each approved on a listening page. Client only, off on first install,
opened from the Effects screen. Biomes and blocks have their own checkbox, volume slider and per-sound list.

- Biomes: a loop for the biome, by day and night where it differs, faded at borders; one-off calls from random directions, never
  while it rains; quieter indoors, under water and in rain. Modded biomes from the mods in BIOME_MATRIX.md are listed by id in assets/barelyheard/biomes.txt; others match by
  the words in their names, and the Nether and the End only ever play their own sounds. Eight
  extra sets (Undergarden, crystal caves, lush End, sky islands, corrupted, enchanted, volcanic, wasteland) cover modded
  biomes nothing vanilla fits.
- Blocks: loops from the nearest blocks within 8, quieter through walls; storm rattles on doors, gates and panes; wind on chains,
  signs, banners and leaves in rain; rain on the roof by its material.
- Vanilla furnace, blast furnace, smoker and campfire crackles are replaced while ours are on.
- No visualizer markers. Volume sliders and mufflers apply to them like to any sound.

## 7. Compatibility

- BEI, JEI, REI, EMI (where each has a build): muffler recipes and information pages.
- SMWTI, and Jade where SMWTI has no build: tier, radius, volume, redstone state.
- ModJS first: sound events, reading and setting volumes, muffler reads and events. Then the KubeJS bridge; recipes are datapack JSON.

## 8. Settings storage

The native config system on Forge and NeoForge. Fabric has none, so the Fabric builds use their own small config file (approved
exception to the setup guide; no extra dependency).
