# NexoCustomOresX 1.6.0

Minecraft Paper plugin for Nexo custom ores, rotating ore worlds, player/operator inventory menus, and optional Geyser UI item textures.

## Highlights

- Nexo 1.29.1 ore definitions, five ore families with stone/deepslate variants, and linked item/block textures.
- Pixel-art inventory canvas for the player profile, ore guide, world gateway, theme selector, language selector, and operator center.
- Custom GUI items use a reserved CustomModelData range. Vanilla icons remain available when Nexo UI items are not registered.
- Ore world generation writes Nexo block data through Bukkit's LimitedRegion and checks configured biomes.
- Nexo's item registry is allowed to finish loading before rotating worlds are initialized. A missing ore definition is skipped rather than replaced by an unregistered Note Block.
- MySQL initialization runs asynchronously with connection/socket timeouts. SQLite remains the default storage option.
- Geyser pack and item mappings provide the UI tile and icon textures on Bedrock. Nexo ore block-state mappings for Bedrock are not included.

## Build

Requires Java 21 and Maven. Build the plugin with:

```sh
mvn -DskipTests package
```

The release JAR is `target/NexoCustomOresX-1.6.jar`.

## Installation

Install the JAR, merge the Nexo item and asset folders from `NexoCustomOresX-1.6-Nexo-assets.zip`, and run `/nexo reload pack` or restart. New plugin configuration files are created when missing; existing files are preserved. See `NexoCustomOresX-1.6-INSTALL.txt` for Geyser setup and world migration notes.

## Runtime considerations

World creation is a synchronous Bukkit operation and can pause a tick on slow storage or large worlds. Startup loads worlds one at a time and avoids retaining spawn chunks, but this cannot guarantee zero latency on every server. Use a restart for release upgrades; PlugMan hot-loading is not the recommended production upgrade path.

The plugin compiles against Paper API 1.21.1 / Java 21. Review and runtime validation against the server's exact Paper, Nexo, and Geyser builds before production deployment.
