# Golden Warp (Fabric, Minecraft 26.2)

Press **R** (rebind in Controls -> "Golden Warp") to teleport to the block you're looking at (up to 96 blocks).

Effects: white-out flash, strobing yellow flashes, yellow screen tint + pulsing vignette, radial speed-lines,
a lightning bolt of particles from start to end, shock-rings, a golden pillar, a double helix around you,
and a yellow aura of glowing particles. Teleport sounds included.

## Build
1. Install **JDK 25** (Minecraft 26.x requires Java 25).
2. `gradle wrapper --gradle-version 9.5.1`  (or open the folder in IntelliJ as a Gradle project)
3. `./gradlew build`  -> jar in `build/libs/warpyellow-1.0.0.jar`
4. Put the jar in your `mods` folder with Fabric Loader (0.19.3+) and Fabric API for 26.2.

Test in dev: `./gradlew runClient`

If Gradle can't find the Fabric API version, grab the latest 26.2 one from https://fabricmc.net/develop
and put it in `gradle.properties` (`fabric_api_version`).

Tweak distance/cooldown in `WarpYellow.java` (MAX_DISTANCE, COOLDOWN_TICKS).
