# NexoCustomOresX 2.0.0

NexoCustomOresX is a Paper plugin that adds five themed mining worlds, configurable Nexo custom ores, 24-hour world rotation, player/operator GUIs, and optional WorldGuard, MMOItems, Geyser, and Floodgate integrations.

## Requirements

- Paper 1.21.11 or a compatible Paper 26.x build. This source targets the Paper 1.21.11 API and Java 21 bytecode; Paper 26.1 and later servers require Java 25 to run.
- Nexo 1.29.1 for custom ore block registration and the supplied Nexo pack assets.
- WorldGuard, WorldEdit, MMOItems, Geyser, and Floodgate are optional integrations.
- Use a full server restart when installing/upgrading. PlugMan hot-load is unsupported because WorldGuard flags and world generators must be initialized during normal plugin loading.

## Build

Run `mvn -DskipTests package` from this directory. The JAR is written to `target/NexoCustomOresX-2.0.jar`.

## Install and upgrade

1. Stop Paper. Make an offline backup of the active `plugins/NexoCustomOresX/` data folder, database, and five custom world folders.
2. Keep `NexoCustomOresX-1.9.jar` as a rollback copy outside the active `plugins/` directory. Install only `NexoCustomOresX-2.0.jar` in `plugins/`; both JARs share one plugin identity and cannot run together.
3. Copy the supplied asset tree into `plugins/Nexo/` so these paths exist: `Nexo/items/NexoCustomOresX/` and `Nexo/pack/assets/nexocustomoresx/`. Regenerate/reload the Nexo pack and let clients download it. Bedrock clients also need the Geyser mappings/pack from the asset bundle.
4. Start the server normally. Missing YAML keys are merged from the new defaults without replacing existing values. A one-time migration turns off the v1.9 shipped auto-pre-generation default and lowers the interval, preventing a large background job from starting after every upgrade. New `messages.yml` and `commands.yml` files are created under `plugins/NexoCustomOresX/` and refreshed on `/nexocustom reload`.
5. Version 2.0 fixes generator settings, but an already-generated Minecraft chunk is not rewritten by a plugin update. To rebuild all five mining worlds, set `keep_one_backup: true` in `plugins/NexoCustomOresX/reset.yml`, make sure disk space is sufficient, then run `/nexocustom worlds reset all confirm` in-game as an operator. This deletes/replaces existing terrain; retain your own offline backup. Afterward, new chunks use the corrected terrain and ore generator.
6. Normal world startup loads the 3 active worlds. The 2 reserve worlds rotate in when the 24-hour cycle advances. World border width is 5000 blocks. Full 5000 x 5000 pre-generation is not instantaneous; keep `pregen.auto_start: false` by default and start it deliberately with `/nexocustom worldgen start <world|all>` when the server has time and storage. Progress is resumable.

## World generation and the reported symptoms

- `ThemedChunkGenerator` previously allowed vanilla noise to be generated before the custom terrain pass. The custom pass filled terrain to its own height but did not clear higher vanilla blocks, which could leave mismatched surfaces, square seams, or foreign terrain pockets. Version 2.0 disables vanilla noise for these worlds.
- The generator also disabled the decoration phase even though its ore veins run through a Bukkit `BlockPopulator`; that suppressed ore placement. Version 2.0 enables the populator stage while still using the custom themed terrain.
- Existing region files keep their old chunks. A reset is required before those two fixes apply to old areas. Nexo must be enabled and the ore item IDs in `ores.yml` must match the Nexo items before custom blocks can be placed.
- Paper writes secondary Bukkit worlds in its configured world/dimension storage. The plugin resets the actual Bukkit world folder it resolves. `plugins/WorldGuard/worlds/` contains WorldGuard region data by world name; old folders such as `aurium_highlands` may be leftovers from previous IDs. They do not generate terrain or make two Minecraft worlds collide. Review them separately and do not delete live region data blindly.
- If freshly reset chunks still show only air/bedrock, or if ore blocks fail to register, collect the startup log, Paper build number, Nexo version, and `/nexocustom antivirus` output; the server-side world files and Nexo registry cannot be diagnosed from a screenshot alone.

## Player commands

| Command | Description | Permission |
|---|---|---|
| `/customores` | Open profile dashboard | `nexocustomores.player.use` |
| `/customores wiki` | Open the custom ore encyclopedia | `nexocustomores.player.use` |
| `/customores worlds` | View all five worlds, including the three active worlds and two reserves | `nexocustomores.player.use` |
| `/customores tp <world>` | Teleport to an active custom mining world | `nexocustomores.player.teleport` |
| `/customores theme [theme-id]` | Open or set a personal interface palette | `nexocustomores.player.theme` |
| `/polyglot [locale]` | Open the language selector or set one of 14 locales | `nexocustomores.player.polyglot` |
| `/customores help` | Show configurable player help | `nexocustomores.player.use` |

Player language choices are saved with user data. Theme choices are saved in `player-themes.yml`. GUI titles use the selected language and theme palette.

## Operator commands

All operator commands require `nexocustomores.admin` or operator status.

| Command | Description |
|---|---|
| `/nexocustom` or `/nexocustom menu` | Open the operator center |
| `/nexocustom antivirus` | Run the plugin integrity/runtime audit |
| `/nexocustom scan [radius]` | Scan loaded nearby chunks for duplicate custom ores |
| `/nexocustom cycle` | Force a 24-hour world rotation |
| `/nexocustom worlds status` | Show active/reserve worlds and rotation time |
| `/nexocustom worlds reset <world|all> confirm` | Reset an approved world after a confirmation token |
| `/nexocustom worldgen start <world|all>` | Resume throttled chunk pre-generation |
| `/nexocustom worldgen status` | Show generation progress |
| `/nexocustom worldgen cancel` | Stop generation safely |
| `/nexocustom rollback <player>` | Restore the latest saved inventory snapshot |
| `/nexocustom ores reload` | Reload ore definitions from `ores.yml` |
| `/nexocustom reload` | Merge defaults and reload plugin configuration |
| `/nexocustom help` | Show configurable operator help |

## Configuration and database

- `messages.yml`: configurable command messages (MiniMessage formatting supported).
- `commands.yml`: editable player/operator help text. Bukkit command declarations and permissions remain in `plugin.yml`.
- `guis.yml` and `menus.yml`: GUI titles, icons, and slot layout.
- `worlds.yml`, `worldgen.yml`, and `reset.yml`: world rotation, border, generation throttle, and reset safety options.
- `ores.yml`: Nexo item IDs and ore generation/mining settings.
- SQLite is initialized automatically under `plugins/NexoCustomOresX/userdata/storage.db`, including the required tables. MySQL is optional and configured in `mysql.yml`; create the database/user and install the matching JDBC driver before selecting MySQL.

## Compatibility and safety notes

This plugin does not use NMS. The build targets Paper API 1.21.11 and Java 21 bytecode for compatibility with 1.21.11-era servers. Paper's runtime requirements change by Minecraft version: 1.21.11 uses Java 21; Paper 26.1+ uses Java 25. Validate the exact Paper, Nexo, and WorldGuard versions before production deployment. Do not load, unload, or reload the plugin with PlugMan.
