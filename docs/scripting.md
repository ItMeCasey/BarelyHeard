# Scripting

With ModJS installed, scripts get a `BarelyHeard` global. With KubeJS, Barely Heard writes `kubejs/startup_scripts/barelyheard.js`
once, which provides the same object as `global.BarelyHeard`. Both are optional.

Volumes and heard sounds are each player's own, so use them in client scripts. Muffler reads and events are for server scripts.

| Call | What it does |
|---|---|
| `volume(id)` | The percentage a sound plays at |
| `setVolume(id, percent)` | A sound's slider, 0 to 200 |
| `setGroupVolume(group, percent)` | A group such as `minecraft:entity.villager` |
| `setModVolume(modId, percent)` | Every sound of a mod |
| `mute(id)`, `reset(id)` | Silence a sound, or remove its sliders |
| `recent()` | Ids heard lately, newest first |
| `radius(tier)` | A muffler tier's reach in blocks |
| `muffler(level, x, y, z)` | `x`, `y`, `z`, `tier`, `radius`, `percent`, `redstone`, `enabled`, or null |
| `on(name, fn)` | Listen to an event |

| Event | Where | Values |
|---|---|---|
| `soundHeard` | client | `id()`, `category()`, `x()`, `y()`, `z()` |
| `mufflerChanged` | server | the same values as `muffler(...)` |

```js
// client_scripts
BarelyHeard.setVolume('minecraft:entity.villager.ambient', 20)
BarelyHeard.on('soundHeard', sound => console.info(sound.id()))
```

The muffler recipes are ordinary datapack recipes (`barelyheard:muffler_1` to `muffler_5`), so datapacks and KubeJS can change
or remove them.
