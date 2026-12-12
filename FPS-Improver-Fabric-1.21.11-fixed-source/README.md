# FPS Improver — Fabric 1.21.11 starter

This is a **source project**, not a prebuilt JAR. It targets Java 21, Minecraft 1.21.11,
Fabric Loader and Fabric API.

## Included in this first pass
- Right Shift opens/closes a compact HUD panel.
- Chest finder lists chests, trapped chests and barrels in the locally loaded area.
- Player radar lists players the client already knows about (no packet tricks or hidden-player reveal).
- Chunk inspector flags loaded chunks with unusually many block entities. This is only a rough inspection heuristic, not proof of a hidden base.

## Important limitations
- Chest finder is currently a coordinate/distance HUD, not through-wall box rendering.
- Player radar only lists entities already tracked by the client.
- Chunk inspection only examines chunks already loaded by the client; it does not fetch or reveal unloaded chunks.
- The in-HUD toggle panel is a starter UI. The module toggles use 1, 2 and 3 while the panel is open.

## Build
1. Install JDK 21.
2. Open this folder in IntelliJ IDEA, or open a terminal here.
3. Run `gradlew build` (Windows: `gradlew.bat build`) after generating the Gradle wrapper, or use a local Gradle installation.
4. The built mod should appear in `build/libs/`.

## Install in Dawn
Use Dawn's Fabric 1.21.11 profile and import the resulting JAR through its Mods tab / local JAR importer.
Keep a backup of the profile before testing.

The code has not been compiled in this environment. If Gradle reports a mapping/API mismatch,
send the complete build error and I can adjust the source.

Revision: edge-triggered menu toggles, scan interval 40 ticks, HUD title corrected, stale lists cleared on disconnect. Source only; build and in-game behavior unverified.
