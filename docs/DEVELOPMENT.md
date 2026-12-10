# Development

This page covers only what differs from [Building and GameTests](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/GRADLE_RUN_TASKS.md).

The film itself (the pad and runway, cameras, captions and stage markers) is `IceSkatesShowcase` in `fabric/src/recording`. `IceSkatesClientGameTest` keeps the checks: item models, the worn trim's texture, the creative tabs and saved hotbar, and where each runway run comes to rest.

`IceSkatesVanillaServerClientGameTest` runs the client GameTests against a plain vanilla server without Ice Skates (MinecraftModConventions starts it). It checks that no Ice Skates item is offered in creative there and that taking one does not get the player kicked, then sends the held-back packet and expects the kick, so the check would catch it. It is not part of `runAllGameTests`:

```shell
./gradlew --no-daemon :fabric:runVanillaServerClientGameTest
```

## Modrinth categories

IceSkates uses `equipment` as its primary category and `transportation` and `game-mechanics` as additional searchable categories.
