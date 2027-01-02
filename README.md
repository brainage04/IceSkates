# IceSkates

IceSkates is a client and server Fabric and NeoForge mod for Minecraft 26.4.1 that adds craftable Ice Skates, Roller Skates, and Ice/Packed Ice/Blue Ice Swords.

## Features

### Progression

| Item | Recipe | Top speed | Durability | Protection |
|---|---|---|---|---|
| Ice skates | leather boots and 2 ice skate blades, or 4 leather and 2 blades | 40 blocks/s on ice and packed ice, 72.7 on blue ice, 2 on most other blocks | 195 | 2 |
| Roller skates | leather boots and 2 roller skate wheels, or 4 leather and 2 wheels | 10.7 blocks/s on any block | 195 | 2 |

| Sword | Recipe | Attack damage | Durability |
|---|---|---|---|
| Ice sword | 2x Ice, 1x Stick | 10 | 2 |
| Packed ice sword | 2x Packed Ice, 1x Stick | 12 | 18 |
| Blue ice sword | 2x Blue Ice, 1x Stick | 14 | 162 |

### Skate mechanics

- Both skates have iron boots' protection and durability, and can be dyed in a crafting table, washed clean in a cauldron, enchanted, and used with armor trims, whose material also colors the blades of ice skates and the wheel frames of roller skates
- On ice, packed ice and blue ice, ice skates are exactly as fast as a boat
- Moving on the ground in skates costs no hunger, but fighting, mining, taking damage and healing still do
- Ice skate blades are 3 sticks over 3 iron ingots, and roller skate wheels are 4 leather and 4 iron ingots around 1 stick
- The Statistics screen shows the distance skated on ice skates
- One in ten chests in igloos and snowy village houses holds ice skate blades
- Both skates follow the player's `friction_modifier` and `air_drag_modifier` attributes
- Seamless integration with vanilla advancements and crafting

## Requirements

- Minecraft 26.4.1
- Java 25+
- [Fabric Loader](https://fabricmc.net/use/) 0.20.0+ with [Fabric API](https://modrinth.com/mod/fabric-api) ([download the latest release](https://modrinth.com/mod/fabric-api/versions)), or [NeoForge](https://neoforged.net/) 26.4.0.0-beta+

## Documentation

- [Building and GameTests](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/GRADLE_RUN_TASKS.md)
- [Releases](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/RELEASE.md)
- [Modrinth publishing](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/MODRINTH.md)
- [CurseForge publishing](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/CURSEFORGE.md)
- [Development](docs/DEVELOPMENT.md) - builds and GameTests
