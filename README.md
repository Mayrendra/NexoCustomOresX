# NexoCustomOresX 2.1.2

Paper 26.3 / Java 25 plugin for five themed mining dimensions with Nexo custom ore blocks, a player profile, English-first menus, a 24-hour 3-of-5 rotation, and operator tools. Nexo 1.29.1 is recommended. MMOItems, WorldGuard, Geyser/Floodgate and Multiverse-Core are optional integrations.

## Install

1. Keep a full server backup and stop Paper cleanly.
2. Copy `NexoCustomOresX-2.1.2.jar` into `plugins/`. Keep the previous `NexoCustomOresX-2.1.1.jar` as a separate backup outside the active plugins folder; do not load both versions together.
3. Install Nexo 1.29.1 and provide the matching resource pack to clients. Install optional integrations only when needed.
4. Start the server once to create/update `plugins/NexoCustomOresX/`. Back up edited YAML before updating. Existing configuration values are retained while new bundled keys are merged.
5. For the included Paper 26.3 dimension archive, stop the server and merge its `dimensions/minecraft/world_*` folders into the primary `level-name` world. Do not overwrite the primary world's `level.dat`. These worlds are version-specific to Paper/Minecraft 26.3.

## Commands

### Players

- `/customores profile` opens the player dashboard. A bare `/customores` prints help.
- `/customores wiki` opens the English ore field guide.
- `/customores worlds` opens the five-world gateway; only the three currently active worlds can be entered.
- `/customores tp <world>` teleports to an active managed world.
- `/customores theme [palette]` opens or selects a personal UI palette.
- `/polyglot` opens language selection; `/polyglot <locale>` selects one of 14 locales.

### Operators (`nexocustomores.admin` or OP)

- `/nexocustom` (alias `/nexucustomores`) or `/nexocustom menu` opens Operator Center.
- `/nexocustom setspawn` explains spawn setup; stand at the desired point in a managed world and run `/nexocustom setspawn confirm`.
- `/nexocustom worlds status|cycle|reset <world|all> confirm` checks rotation, rotates, or resets worlds. Reset regenerates the selected dimension and removes player builds; set `keep_one_backup: true` before running it.
- `/nexocustom worldgen status|start <world|all>|cancel` runs throttled pre-generation.
- `/nexocustom border <world> <size>` sets a border up to 5000 blocks.
- `/nexocustom ores list|info <ore>|reload` inspects or reloads ore configuration.
- `/nexocustom scan <radius>`, `/nexocustom inspect <player>`, `/nexocustom rollback <player>`, `/nexocustom antivirus`, `/nexocustom freeze <player>`, `/nexocustom unfreeze <player>`, `/nexocustom quarantine <player>`, `/nexocustom theme list|setserver <palette>|builder`, `/nexocustom give <player> <nexo_item> [amount]`, `/nexocustom reload`.

## Ore blocks, tools, and resource pack

Ore block placement and models are Nexo custom blocks defined in the Nexo assets, not ModelEngine entities. ModelEngine is intended for animated entity rigs; it is not required for static ore blocks. Nexo handles the configured pickaxe tier and drops. Vanilla pickaxes and MMOItems/crate pickaxes work when their actual Bukkit material meets the ore's Nexo `best_tool` and `minimal_type` settings.

New chunks receive Nexo ore generation. Old managed chunks are scanned in small vertical slices as they load. Vanilla ore blocks are removed and converted to the matching Nexo ore inside its configured depth band; outside that band the original host stone is restored. This migration is lazy so it does not synchronously scan all five 5000x5000 worlds at startup. Ensure Nexo finished loading its item registry and clients accepted the matching resource pack. Install the separate Nexo/Geyser resource asset archive and preserve its `Nexo/items/NexoCustomOresX/` and `Nexo/pack/assets/nexocustomoresx/` paths.

## Plugin load order

The plugin declares Multiverse-Core as a soft dependency so its hooks are available after startup, but it does not also declare `loadbefore: Multiverse-Core`. Those two declarations impose opposing order constraints and caused Paper 26.3 to detect the MMOItems → MythicMobs → Multiverse-Core → NexoCustomOresX → MMOItems/Nexo cycle. The 2.1.2 descriptor keeps optional integration soft-dependencies but has no `loadbefore` edge to Multiverse-Core. MythicMobs, MythicDungeons and ModelEngine are also optional soft-dependencies; no direct API linkage is used. Import worlds after the server has completed startup; existing Paper dimensions can still be loaded and managed by the plugin.

## WorldGuard and hot loading

WorldGuard custom flags must register during plugin `onLoad`, before WorldGuard freezes its registry. `/plugman load` after startup cannot register new flags; restart the server for flag registration. Ordinary WorldGuard BUILD/INTERACT checks remain available when custom flags cannot register. Use clean restarts for install/update; Bukkit plugins are not reliably reloadable.

## Data and compatibility

SQLite is the default local database stored under the plugin data folder. MySQL can be configured in `mysql.yml`. Bundled YAML files are merged on startup; user-defined values are preserved. Paper 26.3 world files must not be downgraded to 26.2/26.1/1.21.11.


## 2.1.2 world rules and ore migration

- Vanilla mob spawning is disabled in the five managed worlds. MythicMobs active entities are allowed through an optional reflection check; other plugin entities using CUSTOM/COMMAND can be allowed in `mobs.yml`. Vanilla natural spawning remains blocked, so MythicMobs rules configured to masquerade as NATURAL may also be blocked. Verify custom spawner behavior with the installed MythicMobs version.
- Leaf decay is canceled in managed worlds, fixing leaves disappearing when generated trees are clipped at chunk edges in older world data. New generator trees also use persistent leaves.
- Added `ore-depths.yml` for themed ore Y bands. Existing chunks receive a rate-limited cleanup pass as they load: vanilla ore blocks are converted to the matching Nexo theme ore when in its configured band, or host stone outside the band. This migration is lazy to avoid a full-world synchronous scan.
- New chunks use the plugin's themed generator and Nexo ore populator. Existing already-generated terrain is not rewritten wholesale. To rebuild a world completely from the current generator, use `/nexocustom worlds reset <world|all> confirm` after setting `keep_one_backup: true` in `reset.yml`. Reset recreates the selected world from the updated deterministic generator when it is reopened; it deletes the old dimension data after moving it to a backup. The supplied Paper 26.3 archive remains the existing pre-generated map payload, not a newly baked 2.1.2 terrain archive.

### Commands

Player: `/customores profile`, `/customores wiki`, `/customores worlds`, `/customores theme`, `/customores tp <world>`, `/polyglot`.

Operator (`nexocustomores.admin`): `/nexocustom menu`, `/nexocustom antivirus`, `/nexocustom scan <radius>`, `/nexocustom cycle`, `/nexocustom ores reload`, `/nexocustom worlds reset <world|all> confirm`, `/nexocustom worldgen start <world|all>`, `/nexocustom setspawn confirm`, `/nexocustom freeze <player>`, `/nexocustom unfreeze <player>`, `/nexocustom quarantine <player>`, `/nexocustom inspect <player>`, `/nexocustom border <world> <size>`, `/nexocustom theme <subcommand>`, `/nexocustom give <player> <item> [amount]`, `/nexocustom reload`. See `commands.yml` and `README.md` for the complete alias/subcommand list.
