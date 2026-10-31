# NexoCustomOresX 1.7.0

Paper plugin for Nexo 1.29.1 custom ores, pixel-art inventory interfaces, world rotation, player utilities, and operator tools.

## Build

- Java compiler target: 21 bytecode, runnable on Java 21 and Java 25. Paper 1.21.11 requires Java 21; Paper 26.1+ requires Java 25.
- API compile target: Paper 1.21.11. Newer Paper 26.1, 26.2, and 26.3 use the Bukkit-compatible API surface here, but should be validated on each server build before production.
- Run `mvn -DskipTests package`. The release JAR is `target/NexoCustomOresX-1.7.jar`.

## Install

1. Keep NexoCustomOresX-1.6.jar as a backup. Install 1.7 in place of the active 1.6 file (do not load both copies simultaneously; they share the same plugin name/data folder). Restart the server fully.
2. Merge `Nexo/items/NexoCustomOresX` and `Nexo/pack/assets/nexocustomorex` from the companion asset ZIP into Nexo, then reload the Nexo pack or restart. Preserve existing server configs.
3. For Bedrock, install included Geyser mappings and resource pack as documented in `NexoCustomOresX-1.7-INSTALL.txt`.

## PlugMan load error

Paper 26.3 rejects the legacy `BukkitScheduler#runTaskTimer(Plugin, Runnable, long, long)` overload and throws `UnsupportedOperationException`. 1.7 uses `BukkitRunnable#runTaskTimer(Plugin, long, long)` for repeating tasks. WorldGuard custom flags are also only registerable before its flag registry closes; PlugMan loads after that point, so flags may be unavailable during hot-load. Use a full restart to register them correctly. PlugMan hot-loading is not supported for reliable lifecycle initialization of this plugin.

## Compatibility notes

The JAR targets Java 21 class files, which Java 25 can run. It was compiled against Paper 1.21.11 and source avoids NMS. This is a compatibility baseline, not a claim that all Paper forks/builds have been runtime-tested. Java 26 is not a supported runtime target; for the requested Minecraft versions use Java 21 on 1.21.11 and Java 25 on 26.1/26.2/26.3.
