# NexoCustomOresX 2.1.1

Paper 26.3 / Java 25 plugin for five themed mining dimensions with Nexo custom ore blocks, a player profile, English-first menus, a 24-hour 3-of-5 rotation, and operator tools. Nexo 1.29.1 is recommended. MMOItems, WorldGuard, Geyser/Floodgate and Multiverse-Core are optional integrations.

## Install

1. Keep a full server backup and stop Paper cleanly.
2. Copy `NexoCustomOresX-2.1.1.jar` into `plugins/`. Keep the previous `NexoCustomOresX-2.0.jar` as a separate backup outside the active plugins folder; do not load both versions together.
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
- `/nexocustom worlds status|cycle|reset <world|all> confirm` checks rotation, rotates, or resets worlds. Reset deletes selected dimension data; make a backup first.
- `/nexocustom worldgen status|start <world|all>|cancel` runs throttled pre-generation.
- `/nexocustom border <world> <size>` sets a border up to 5000 blocks.
- `/nexocustom ores list|info <ore>|reload` inspects or reloads ore configuration.
- `/nexocustom scan <radius>`, `/nexocustom inspect <player>`, `/nexocustom rollback <player>`, `/nexocustom antivirus`, `/nexocustom freeze <player>`, `/nexocustom unfreeze <player>`, `/nexocustom quarantine <player>`, `/nexocustom theme list|setserver <palette>|builder`, `/nexocustom give <player> <nexo_item> [amount]`, `/nexocustom reload`.

## Ore blocks, tools, and resource pack

Ore block placement and models are Nexo custom blocks defined in the Nexo assets, not ModelEngine entities. ModelEngine is intended for animated entity rigs; it is not required for static ore blocks. Nexo handles the configured pickaxe tier and drops. Vanilla pickaxes and MMOItems/crate pickaxes work when their actual Bukkit material meets the ore's Nexo `best_tool` and `minimal_type` settings.

New chunks receive Nexo ore generation. Existing managed chunks receive a bounded, one-time custom-ore backfill as they load; existing vanilla ore is preserved. To replace old terrain and vanilla ore completely, back up and reset the managed worlds or create fresh worlds. Ensure Nexo finished loading its item registry and clients accepted the matching resource pack. Install the separate Nexo/Geyser resource asset archive and preserve its `Nexo/items/NexoCustomOresX/` and `Nexo/pack/assets/nexocustomoresx/` paths.

## Plugin load order

The plugin declares Multiverse-Core as a soft dependency so its hooks are available after startup, but it does not also declare `loadbefore: Multiverse-Core`. Those two declarations impose opposing order constraints and caused Paper 26.3 to detect the MMOItems → MythicMobs → Multiverse-Core → NexoCustomOresX → MMOItems/Nexo cycle. The 2.1.1 descriptor removes the conflicting load-before edge. Import worlds after the server has completed startup; existing Paper dimensions can still be loaded and managed by the plugin.

## WorldGuard and hot loading

WorldGuard custom flags must register during plugin `onLoad`, before WorldGuard freezes its registry. `/plugman load` after startup cannot register new flags; restart the server for flag registration. Ordinary WorldGuard BUILD/INTERACT checks remain available when custom flags cannot register. Use clean restarts for install/update; Bukkit plugins are not reliably reloadable.

## Data and compatibility

SQLite is the default local database stored under the plugin data folder. MySQL can be configured in `mysql.yml`. Bundled YAML files are merged on startup; user-defined values are preserved. Paper 26.3 world files must not be downgraded to 26.2/26.1/1.21.11.
