# NexoCustomOresX 1.9.0

Paper plugin for Nexo 1.29.1 custom ores, five themed mining worlds, compact English inventory GUIs, world rotation, and operator tools.

## Requirements and build

- Java 21 bytecode; source compiles against Paper API 1.21.11. Run the server with the Java version required by the exact Paper release you install.
- Nexo 1.29.1 is required for custom ore blocks and Nexo item models. WorldGuard, WorldEdit, Geyser/Floodgate, and MMOItems are optional integrations.
- Build from this source folder with `mvn -DskipTests package`. The output is `target/NexoCustomOresX-1.9.jar`.
- This build was compiled against Paper 1.21.11 API. It does not use NMS, but no binary can promise compatibility with every future Paper build; verify it against the exact server and companion-plugin versions.

## Install and upgrade

1. Stop the server and back up `plugins/NexoCustomOresX/`, your world folder, and database.
2. Keep `NexoCustomOresX-1.8.jar` as an offline backup. Put only `NexoCustomOresX-1.9.jar` in the active `plugins/` folder; both versions have the same plugin identity and must not be loaded together.
3. Install the supplied Nexo asset files in `plugins/Nexo/items/NexoCustomOresX/` and `plugins/Nexo/pack/assets/nexocustomoresx/`. Reload Nexo's pack and have clients accept the refreshed resource pack. Bedrock players also need the matching Geyser pack/mappings.
4. Start or fully restart Paper. Do not use PlugMan to load, unload, or reload this plugin. WorldGuard flags must be registered during server startup, and world resets must wait for Paper's asynchronous chunk writes to settle.
5. Existing YAML files are merged with newly bundled defaults: missing keys are added and existing values are preserved. Review `worlds.yml`, `worldgen.yml`, and `reset.yml` after upgrading.

## Player commands

| Command | Function | Permission |
|---|---|---|
| `/customores` | Open profile and dashboard | `nexocustomores.player.use` |
| `/customores wiki` | Open the ore field guide | `nexocustomores.player.use` |
| `/customores worlds` | Open the five-world gateway | `nexocustomores.player.use` |
| `/customores theme` | Open the personal palette selector | `nexocustomores.player.theme` |
| `/customores tp <world>` | Teleport to an active whitelisted world | `nexocustomores.player.teleport` |
| `/polyglot [language]` | Open the language GUI or set a locale code | `nexocustomores.player.polyglot` |
| `/customores help` | Show player command help | `nexocustomores.player.use` |

Only these world IDs are accepted: `world_aurium_highlands`, `world_frostite_glacier`, `world_moonstone_caverns`, `world_sunstone_barrens`, and `world_voidite_abyss`. Three are active and two are reserves. The active set rotates every 24 hours. Each world has a 5,000 x 5,000 block border.

## Operator commands

All `/nexocustom` commands require `nexocustomores.admin` (default: OP); console can run commands that do not need a player location.

- `/nexocustom` or `/nexocustom menu` — Operator Center GUI.
- `/nexocustom antivirus` — Integrity audit of plugin files and JVM threads.
- `/nexocustom inspect <player>` — Show online player mining and security data.
- `/nexocustom scan [radius 1-5]` — Incrementally scan already-loaded nearby chunks; the scan does not load chunks.
- `/nexocustom rollback <player>` — Restore an online player's latest inventory snapshot.
- `/nexocustom freeze <player>` / `/nexocustom unfreeze <player>` — Apply or remove security lockdown.
- `/nexocustom quarantine <player>` — Freeze an online player and move them above the safe spawn location.
- `/nexocustom cycle` — Force the 24-hour rotation.
- `/nexocustom worlds status|cycle` — Inspect or rotate the active/reserve world set.
- `/nexocustom worlds reset <world|all> confirm` — Reset one or all whitelisted worlds. This unloads worlds and erases their generated chunks; back up first.
- `/nexocustom worldgen start <world|all>` / `status` / `cancel` — Start or manage throttled full-border generation. Progress is saved in `worldgen-progress.yml`.
- `/nexocustom ores reload|list|info <ore>` — Inspect and reload `ores.yml`.
- `/nexocustom theme list|setserver <theme>|builder` — Manage interface palettes.
- `/nexocustom border <world> <size>` — Set a border up to 5,000 blocks.
- `/nexocustom give <player> <nexo_item_id> [amount 1-64]` — Give a registered Nexo item.
- `/nexocustom reload` — Merge new defaults and reload plugin YAMLs.

The profile, world gateway, palette, language, and operator GUIs use short inventory titles so the Nexo frame textures do not clip the text. Their labels and lore are in English; the language GUI still lets players select one of 14 chat locales.

## Worlds, ores, performance, and reset behavior

The plugin creates the five themed worlds and generates chunks using the built-in terrain generator. Nexo must finish registering custom block IDs before ore generation starts. New chunks get the surface and deepslate ore variants configured in `ores.yml`. Existing saved chunks are not rewritten automatically; reset them to regenerate the terrain and ore veins.

`worldgen.yml` enables progressive generation by default. A 5,000 x 5,000 square is about 98,596 chunks per world and 492,980 chunks across all five. At the conservative default request rate, this takes many hours and requires substantial storage. The work is asynchronous and checkpointed, but disk/CPU capacity still matters. Set `pregen.auto_start: false` to opt out, or adjust `pregen.interval_ticks` carefully.

When a world leaves the 24-hour rotation, it is unloaded, its Paper world folder is resolved (including modern `world/dimensions/minecraft/<world-id>` storage), and only that whitelisted world directory is reset. A pending chunk-generation request is allowed to finish first; a short drain interval follows unload before disk cleanup. `reset.yml: keep_one_backup: true` retains the previous copy under `.nexocustomoresx-reset-backups/` and uses additional disk space.

A `Failed to write chunk data` / `AccessDeniedException` is an operating-system or server-host filesystem problem, not a WorldGuard flag error. Ensure the server process owns and can write the world `entities/`, `region/`, and `poi/` folders; stop duplicate server processes; check read-only mounts and hosting-panel permissions. The pre-generation task now checks the world `entities/` folder before it starts and stops after repeated chunk failures. It cannot override filesystem ownership or ACLs.

## Database setup

No manual database creation is needed with the default configuration. On first startup, the plugin creates `plugins/NexoCustomOresX/userdata/storage.db` and the userdata/vault tables automatically. Back up this file with the server stopped.

For a shared MySQL/MariaDB database, create a database and a dedicated account, then set `storage.type: MYSQL` and the matching host, port, database, username, and password in `plugins/NexoCustomOresX/mysql.yml`. The JDBC MySQL Connector/J driver must also be available to the server/plugin class loader. Keep credentials private and grant that account access only to this plugin database.

