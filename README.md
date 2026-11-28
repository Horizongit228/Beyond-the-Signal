# Beyond the Signal v0.3.1 — Radio Observatory

Minecraft Java 1.21.1 / Fabric / Java 21.

## Gameplay
- Craft a receiver and place it under open sky. Right-click to open the live spectrum and waterfall. Auto scans once per second; sound is optional.
- Build a fixed stepped 3x3 reflector within four blocks horizontally and one block vertically of the receiver. The antenna beam is simulated, not a physical rotating dish.
- From the mount (y=0), put two mast blocks at y=1 and y=2, a feed at y=3 in the center. Put four dish panels in the cardinal positions at y=2 and four corner panels at y=3. Keep the sky clear above it.
- Right-click the mount to cycle cardinal directions; sneak-right-click cycles simulated elevation 30/60/90 degrees. The console reports whether the array is assembled and aligned. Direction and elevation of the artificial source change by in-game day.
- Tune and scan. Without alignment the normal source is only a candidate. Rare binary frames appear during certain nights on different channels.
- Carry blank cartridges; use RECORD on a stable signal. Hold a filled cartridge and right-click the signal decoder to read its raw binary and ASCII payload. The item retains data across saves.
- Four construction blocks and five equipment blocks have custom pixel textures, recipes, loot tables and models. The antenna is an assembled multiblock; the angle indicator rotates, the physical reflector does not.

## World generation
Two vanilla jigsaw-based structures generate in new chunks in selected Overworld biomes: abandoned radio station (24-chunk spacing) and radio observatory (40-chunk spacing).
For manual testing:
```
/locate structure beyond_the_signal:abandoned_radio_station
/locate structure beyond_the_signal:radio_observatory
/place structure beyond_the_signal:radio_observatory
```
Existing explored chunks are unchanged. Enable Generate Structures in world creation and use a normal Overworld. Both structures use a single rigid starting template with jigsaw depth 1. Their spacing is reduced and eligible land biomes expanded. CI now runs a fresh-server locate smoke test in addition to the build. If locate fails, try /place template beyond_the_signal:abandoned_radio_station in a disposable world and attach latest.log to the issue.

## Build
Requires JDK 21, Gradle 8.8, Fabric Loader 0.16.14 and Fabric API 0.102.1+1.21.1.
`gradle build` runs unit tests and creates the JAR in build/libs. `gradle runClient` opens the development client. GitHub Actions uploads the JAR on successful build.
Creative: dedicated Beyond the Signal tab (receiver icon), all 12 items and blocks.

## Manual smoke test
1. Place both structures and check all models, textures and block states.
2. Build the array, check incomplete/obstructed/ready states, tune mount.
3. For a known rare window set day/time to 38000 ticks; test channel 3 (zero-based 2) with the correct aim. At day 1 the simulated direction index is 1 (west) and elevation is 30 degrees.
4. Record with and without a blank cartridge, decode, save/reload.
5. Check receiver GUI, sound and multiplayer. The simulation uses fictional local signals, not an external radio connection.
