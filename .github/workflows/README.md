# AimTrace (Fabric 1.21.11, client-only)

Projectile trajectory preview: 🟨 block, 🟩 mob, 🟦 player. Client-only, no packets, works on any server.
Supports: bow, crossbow (charged), trident, ender pearl, snowball, egg, splash/lingering potion, XP bottle.

## Build (JDK 21 needed)
1. Go to https://fabricmc.net/develop, choose Minecraft 1.21.11, name it "aimtrace", and download the template.
   This gives you the Gradle wrapper and the exact correct versions.
2. Copy into the template: `src/main/java/com/mropbhaiz/aimtrace/*`, `src/main/resources/fabric.mod.json`.
   Copy the version numbers from the template into this project's `gradle.properties` if you use this project directly.
   Use `mappings loom.officialMojangMappings()` (Mojang names), as in this project's build.gradle.
3. Run `./gradlew build` (Windows: `gradlew build`). The jar is in `build/libs/aimtrace-1.0.0.jar` (not the -sources jar).
4. Put the jar in `.minecraft/mods` together with Fabric API.

## Use
- `/aimtrace` opens the settings screen, `/aimtrace toggle` turns it on/off.
- Config file: `.minecraft/config/aimtrace.json`

## If it does not compile
This was written without being able to compile (Fabric's Maven was not reachable), and 1.21.x changed rendering/API names often.
Most likely fix spots:
- `TrajectoryRenderer`: `context.matrices()`, `context.consumers()`, `getMainCamera().position()`, `.setLineWidth(...)`, `getGameTimeDeltaPartialTick(false)`
- `WorldRenderEvents.AFTER_ENTITIES` (may be named differently in your Fabric API version)
- `TrajectorySimulator`: `level.getMinY()`, `CrossbowItem.isCharged`, `p.onGround()`
Send the compiler error text and each one is a one-line fix.
