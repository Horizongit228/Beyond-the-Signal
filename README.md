# Beyond the Signal

Minecraft Java 1.21.1 / Fabric / Java 21. Version 0.2.0.

## Receiver console
Craft a Radio Receiver from three copper ingots, two iron ingots, redstone and an amethyst shard. Place under open sky in the Overworld. Right-click with an empty hand to open the console. Tune with the arrow buttons, scan manually or enable AUTO (one sample per second). SOUND toggles receiver feedback for this console session. Shift-right-click still tunes without opening the screen.

The eight-channel spectrum shows relative simulated power; the waterfall shows the last 24 samples during the current GUI session. A narrow-band candidate can be found near the repeating signal. Thunder and obstructions affect the readings. Radio noise is original synthesized mono OGG audio; tuning and detection cues reuse vanilla audio. The simulation does not use real radio data or network requests.

The server validates console distance/block, owns the tuning and computes spectral samples. The channel persists in block state; the console history and sound/auto switches are session-only. No permanent recordings yet.

## Build
Requires JDK 21, Gradle 8.8, Fabric Loader 0.16.14 and Fabric API 0.102.1+1.21.1.
`gradle build` runs unit tests and creates the remapped JAR in build/libs. `gradle runClient` opens the development client. GitHub Actions also uploads the JAR on successful build.
Creative: Functional Blocks or `/give @s beyond_the_signal:radio_receiver`.

## Manual smoke test
Open console, tune, scan, enable auto, mute, cover receiver and try thunder. Check waterfall updates and multiplayer state synchronization. Break receiver or walk away while GUI is open; it should close. Reopen world and verify stored frequency.
