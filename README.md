# Auto Coords Logger

A Minecraft Fabric client-side mod that automatically logs your coordinates for important events.

## Features

Automatically logs coordinates when:

- **Death** - Never lose your items again
- **PvP Combat** - Track where fights started and who you killed
- **Portal Travel** - Nether and End portal coordinates (both sides)
- **Teleports** - Server teleports, Ender Pearls, End Gateways
- **Bed Spawn** - Track your spawn point changes
- **Rare Item Drops** - Log when you accidentally drop valuable items

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/)
2. Install [Fabric API](https://modrinth.com/mod/fabric-api)
3. Download the latest release from [Releases](../../releases)
4. Place the `.jar` file in your `.minecraft/mods` folder

## Usage

The mod works automatically! Logs are saved to `.minecraft/coord_logs/`

### Commands

- `/coordslogger` - Show status
- `/coordslogger debug` - Toggle debug mode (shows events in chat)

### Log Format

```
[HH:MM:SS] [X Y Z] [dim: dimension] [EVENT: event_name]
```

Example:

```
[14:32:07] [1024 64 -2048] [dim: minecraft:overworld] [EVENT: DEATH]
[14:33:01] [8 64 -160] [dim: minecraft:nether] [EVENT: NETHER_PORTAL_ARRIVED]
```

## Technical Details

- **Minecraft Version**: 1.21.4
- **Mod Loader**: Fabric
- **Side**: Client-only
- **Dependencies**: Fabric API

## Building

```bash
./gradlew build
```

The built jar will be in `build/libs/`

## License

This project is licensed under CC0-1.0 - see the [LICENSE](LICENSE) file for details.
