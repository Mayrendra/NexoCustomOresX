# NexoCustomOresX — Fase 10: pre-generated worlds (Paper 26.3)

This delivery contains five fresh themed worlds generated with Paper 26.3, Nexo 1.29.1, and NexoCustomOresX 2.1.3. Full Chunky tasks completed for each world at a 7,000-block square footprint centered at 0,0. The playable world border is 5,000 x 5,000.

## Included files

- `container/world/dimensions/minecraft/<world-id>/` — the five pre-generated Paper dimension folders with region and data files.
- `plugins/Nexo-1.29.1.jar` — the Nexo runtime JAR supplied for this task.
- `plugins/NexoCustomOresX-2.1.3.jar` — rebuilt plugin with the Paper 26.3 world generator.
- `plugins/Nexo/` — the provided Nexo item/block asset definitions and resource-pack source files.
- `plugins/NexoCustomOresX/` — matching plugin configs, including safe spawn Y values and 5,000 borders.
- `source/` — source for NexoCustomOresX 2.1.3.
- `Fase10-Preview-1440p.html` — 2560 x 1440 schematic preview. It is an HTML atlas, not a recorded gameplay video.
- `FASE10-CHUNK-AUDIT.json` — full region-chunk and NBT palette scan results.

## Installation on your server

1. Stop Paper and back up `world/` and `plugins/`.
2. Unzip this archive. Merge the contents of `container/world/dimensions/minecraft/` into your server's existing `world/dimensions/minecraft/` directory. Do not replace the server's root `world/level.dat`, primary-world regions, Nether, or End.
3. Install `Nexo-1.29.1.jar` and `NexoCustomOresX-2.1.3.jar` in `plugins/`. Merge `plugins/Nexo/` into the Nexo data folder and `plugins/NexoCustomOresX/` into the custom plugin data folder. Let Nexo regenerate/serve its resource pack after startup.
4. Keep WorldGuard and Multiverse-Core installed. Do not create these names with `VoidGen`; let NexoCustomOresX load the included dimension folders with its themed generator.
5. Start Paper 26.3 and wait for the Nexo registry and all five `[WorldRotation] Loading custom world` messages. Then check `/mv list` and teleport with `/mvtp world_aurium_highlands`, `/mvtp world_frostite_glacier`, `/mvtp world_moonstone_caverns`, `/mvtp world_sunstone_barrens`, or `/mvtp world_voidite_abyss`.

The plugin sets each world's spawn at x=0,z=0 and the audited safe surface y listed below. It also applies a centered 5,000-block world border. If you already have worlds with these names created using VoidGen, stop the server, back them up, and remove/unload those old world folders before installing the new dimension folders.

## Generation and scan report

Paper 26.3 / Nexo 1.29.1 / Chunky 1.5.3:

| World | Chunky task | Full NBT chunks | Region files | Safe spawn | Nexo ore states |
|---|---:|---:|---:|---:|---|
| `world_aurium_highlands` | 192,721 / 100% | 192,721 | 256 | (0, 137, 0) | note 1, 2 |
| `world_frostite_glacier` | 192,721 / 100% | 192,721 | 256 | (0, 135, 0) | note 7, 8 |
| `world_moonstone_caverns` | 192,721 / 100% | 192,721 | 256 | (0, 113, 0) | note 5, 6 |
| `world_sunstone_barrens` | 192,721 / 100% | 192,721 | 256 | (0, 105, 0) | note 3, 4 |
| `world_voidite_abyss` | 192,721 / 100% | 192,721 | 256 | (0, 102, 0) | note 9, 10 |

Each scan parsed 212,521 stored chunks, with zero NBT parse failures and zero vanilla ore palette entries. The 192,721 Chunky target chunks in every world reached `minecraft:full`. Paper also wrote an extra 19,800 outer neighbor chunks in lower generation statuses (`initialize_light` through `structure_starts`) beyond the Chunky target; these form an 11-chunk outside ring and are outside the 7,000-block generated target. The playable border is much farther inward at 5,000 x 5,000.

Vanilla ores are not emitted by the themed generator. Custom ore blocks are the Nexo `minecraft:note_block` states shown in the table, so Nexo and its resource pack must be active for their custom visuals and Nexo interactions. Vanilla natural mob generation/spawn reasons are disabled in the five worlds; `CUSTOM` and `COMMAND` spawns are allowed.

Ore bands from `ore-depths.yml`:

| World | Ore band | Deep variant |
|---|---|---|
| Aurium | Y 0–128 | Y −64 to −1 |
| Sunstone | Y 0–128 | Y −64 to −1 |
| Moonstone | Y −48 to 48 | Y −64 to −49 |
| Frostite | Y 40–180 | Y −64 to 39 |
| Voidite | Y −40 (rare) | Y −64 to −41 |

## Mob runtime dependency

MythicMobs, ModelEngine, and MythicDungeons runtime JARs/configs were not included in the supplied files, so custom mob spawning/model/dungeon behavior could not be exercised in the test server. The plugin retains its optional MythicMobs recognition hook, while the generator and spawn listener suppress vanilla natural mobs. Install and configure those plugins separately if the worlds should contain their custom mobs.

## Preview

Open `Fase10-Preview-1440p.html` in a browser for the 2560 x 1440 atlas preview. It is a schematic rendering of the five themes, not a live Minecraft capture or video.
