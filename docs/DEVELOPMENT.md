# Development

This page covers only what differs from [Building and GameTests](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/GRADLE_RUN_TASKS.md).

The film itself (the platform, scenes, captions and what each scene must prove) is `IceSkatesShowcase` in `fabric/src/recording`. `IceSkatesClientGameTest` keeps the checks: item models, the creative tabs and the saved hotbar.

`IceSkatesTrimClientGameTest` photographs all trim patterns on both skates and compares each picture with the pattern's texture.

`IceSkatesVanillaServerClientGameTest` runs the client GameTests against a plain vanilla server without Ice Skates (MinecraftModConventions starts it). It checks that no Ice Skates item is offered in creative there and that taking one does not get the player kicked, then sends the held-back packet and expects the kick, so the check would catch it. It is not part of `runAllGameTests`:

```shell
./gradlew --no-daemon :fabric:runVanillaServerClientGameTest
```

## Modrinth categories

IceSkates uses `equipment` as its primary category and `transportation` and `game-mechanics` as additional searchable categories.
