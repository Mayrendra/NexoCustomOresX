# NexoCustomOresX 1.8.0

Paper plugin for Nexo 1.29.1 custom ores and minerals, five whitelisted ore worlds, themed inventory GUIs, player settings, and operator utilities.

## Requirements and build
- Java 21 bytecode; tested compilation with JDK 26.0.2 and Paper API 1.21.11. Paper 1.21.11 runs on Java 21; Paper 26.1+ requires Java 25.
- Paper API baseline: 1.21.11. The plugin avoids NMS, but test against your exact Paper build and companion plugins before production.
- Build: `mvn -DskipTests package`; output: `target/NexoCustomOresX-1.8.jar`.

## Install / upgrade
1. Keep `NexoCustomOresX-1.7.jar` as a backup outside the active `plugins` directory. Do not run both JARs together; they share plugin identity and data folder.
2. Put `NexoCustomOresX-1.8.jar` in `plugins/` and fully restart. This plugin is not safe to hot-load with PlugMan.
3. Merge the asset archive folders into `plugins/Nexo/items/NexoCustomOresX/` and `plugins/Nexo/pack/assets/nexocustomoresx/`. Run `/nexo reload pack`, accept the updated pack, and restart clients if textures are cached.
4. Version 1.8 merges newly bundled YAML defaults into existing plugin YAMLs, preserving existing values while adding new default keys. Back up configs before upgrading.
5. With the server stopped, back up and move old `world_*` folders out of the server root, then extract `NexoCustomOresX-1.8-worlds.zip` there. It contains valid Minecraft world saves and spawn-region chunks. Existing folders must be moved first; extracting over them will not replace old chunks.

## Player commands
| Command | Function | Permission |
|---|---|---|
| `/customores` | Profile and dashboard GUI | `nexocustomores.player.use` |
| `/customores wiki` | Ore encyclopedia | `nexocustomores.player.use` |
| `/customores worlds` | Five-world gateway; shows current rotation availability | `nexocustomores.player.use` |
| `/customores tp <world>` | Teleport to an active whitelisted ore world | `nexocustomores.player.teleport` |
| `/customores theme [theme]` | Theme selector or choose a palette | `nexocustomores.player.theme` |
| `/customores stats` | Profile and mining stats | `nexocustomores.player.stats` |
| `/polyglot [language]` | Language selector / switch among 14 locales | `nexocustomores.player.polyglot` |

Allowed world IDs are `world_aurium_highlands`, `world_frostite_glacier`, `world_moonstone_caverns`, `world_sunstone_barrens`, and `world_voidite_abyss`. Exactly three are active and two are reserves. Every 24 hours, two reserves enter and two closing worlds are reset to their pristine theme terrain; one active world stays open. Teleport remains limited to active worlds. Unknown names from `worlds.yml` are discarded. The world border and generated island footprint are 5,000 x 5,000 blocks. New chunks use the matching theme generator; saved chunks are never silently changed.

## Operator commands
Requires `nexocustomores.admin` (default: OP).
- `/nexocustom` or `/nexocustom menu` — Operator Center GUI.
- `/nexocustom antivirus` — JVM/runtime integrity audit.
- `/nexocustom scan [radius 1-5]` — Incremental scan of already-loaded chunks.
- `/nexocustom cycle` — Force the 24-hour world rotation.
- `/nexocustom worlds status|cycle` — Show active and reserve worlds or rotate them immediately.
- `/nexocustom worlds reset <world|all> confirm` — Reset one or all whitelisted islands after evacuating players.
- `/nexocustom worldgen start <world|all>` — Resume throttled pre-generation for the complete 5,000 x 5,000 block border.
- `/nexocustom worldgen status|cancel` — Check or stop generation; progress is saved for restart.
- `/nexocustom ores reload|list|info <ore>` — Ore configuration tools.
- `/nexocustom rollback <player>` — Restore the latest online player's saved inventory snapshot.
- `/nexocustom reload` — Merge defaults and reload plugin configurations.
- Other tools: `inspect`, `freeze`, `unfreeze`, `quarantine`, `border`, `theme`, `give`. Use `/nexocustom help` for in-game help.

Aliases: `/customores` = `oremenu`, `oreportal`, `ores`; `/nexocustom` = `nc`, `nexoc`, `nexoadmin`, `nexuscustom`.

## Nexo assets, GUI, and Geyser
All Java pack item models and textures use the single namespace `nexocustomoresx`. The Nexo item definitions and their model/texture references share that namespace. The GUI uses inventory item tiles; it does not replace Minecraft's built-in chest-screen texture.
For Bedrock, install the included Geyser custom mapping and pack separately, enable custom content, and restart Geyser. Java server resource packs and Bedrock packs are separate formats.

## Notes
- WorldGuard custom flags register during plugin `onLoad`; PlugMan loads too late after the WorldGuard registry locks them. Restart the full server after installing/upgrading.
- Five themed terrain generators are built into the plugin: Aurium Highlands, Frostite Glacier, Moonstone Caverns, Sunstone Barrens, and Voidite Abyss. Each world ZIP has a real `level.dat` and region files with 1,089 saved spawn-area chunks. The remaining border is generated progressively by the plugin. The supplied spawn chunks came from the earlier 1.8 terrain pass; run `/nexocustom worlds reset all confirm` once to rebuild them with the current generator. Use Paper 1.21.11 or a compatible newer Paper build and do not downgrade generated world data.
- A full 5,000 x 5,000 square is 314 x 314 chunks (98,596 chunks) per island, or 492,980 chunks for all five. `worldgen.yml` starts a low-rate asynchronous pre-generation job after Nexo's item registry is ready; progress is checkpointed in `worldgen-progress.yml` so restarts resume it. This is a large workload and can take many hours while using substantial disk space. Lower the rate or disable `pregen.auto_start` if your server needs more headroom.
- Ore generation is attached to new chunks, including surface and deepslate variants. Ore biome filters now match the five generated biomes. Saved chunks are not retroactively changed; run the reset command once to rebuild old spawn chunks and place the latest ore veins.
- Worlds that leave rotation are unloaded, reset off the server thread, and regenerated when needed. To refresh all older world terrain once, run `/nexocustom worlds reset all confirm`. To retain the last old copy, set `reset.yml: keep_one_backup: true`; backups go under `.nexocustomoresx-reset-backups/` in the server root and use extra disk space.
