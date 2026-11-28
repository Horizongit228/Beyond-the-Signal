# Beyond the Signal

A Minecraft Java 1.21.1 / Fabric mod about radio astronomy and an unknown civilization beyond the world.

## Prototype 0.1.0

- Craft a Radio Receiver from copper, iron, redstone and an amethyst shard.
- Place it under an unobstructed sky in the Overworld.
- Sneak + right-click with an empty hand to cycle eight frequencies.
- Right-click with an empty hand to scan. During thunderstorms, reception is degraded.
- Look for a narrow-band signal with a repeating sequence. It is simulated locally; the mod never connects to real radio equipment or external services.

This is a minimal gameplay prototype: block-state tuning persists in the world; the receiver reuses vanilla textures and reports results in chat. No custom GUI, antenna multiblock, persistent signal log or energy system yet.

## Build and run

Requires JDK 21 and Gradle 8.8. Install Gradle or generate a wrapper with `gradle wrapper --gradle-version 8.8`.

```sh
gradle build
gradle runClient
```

The remapped mod JAR is generated in `build/libs/` (use the one without the `-sources` suffix). Install Fabric Loader 0.16.14 and Fabric API 0.102.1+1.21.1 alongside the mod.

Creative mode: Functional Blocks tab, or `/give @s beyond_the_signal:radio_receiver`.

## Manual smoke test

1. Start a 1.21.1 world, place a receiver outdoors and scan on channel 1.
2. Cycle all eight channels and compare the readings.
3. Confirm the selected channel persists after saving and reopening.
4. Cover the receiver with a solid block; scan again. Test in a thunderstorm and in the Nether.
5. Break the receiver with a pickaxe and check the item drop.

`gradle test` exercises the pure signal model.
