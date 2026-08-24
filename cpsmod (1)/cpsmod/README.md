# CPS Watcher (Fabric mod)

A client-side Minecraft mod that tracks clicks-per-second (CPS) in real time.

- **Your own CPS** — shown top-left, turns red with a "⚠ FAST" tag at 20+.
  Tracked from your raw mouse input (left/right shown separately as `L:`/`R:`).
- **Other nearby players** — the server sends every client an arm-swing
  animation packet whenever a player attacks/swings their hand. This is the
  same signal every "who's autoclicking" overlay relies on, since you can't
  see anyone else's raw input, only the resulting animation. The mod tracks
  swings-per-second per player from that packet, and lists anyone at/above
  the threshold under a "⚠ Fast clickers nearby:" line, live, with their
  name and CPS. The line disappears the moment they drop back below it.

Note this is an *estimate* for other players — it counts observable swing
animations, which is what any "no raw input access" client mod is limited
to. It won't be quite as precise as your own locally-measured CPS, and it
can't see players outside your render/entity-tracking distance.

## Requirements

- Java 21+ (JDK)
- Minecraft 1.21.1
- [Fabric Loader](https://fabricmc.net/use/) installed for 1.21.1
- [Fabric API](https://modrinth.com/mod/fabric-api) mod jar in your `mods` folder (this mod depends on it)

## Project layout

```
cpsmod/
├── build.gradle
├── gradle.properties
├── settings.gradle
└── src/
    ├── main/resources/
    │   ├── fabric.mod.json
    │   └── cpsmod.mixins.json
    └── client/java/net/cpsmod/
        ├── CpsTracker.java           # your own rolling 1-second click window
        ├── PlayerCpsTracker.java     # per-player rolling window for others
        ├── CpsModClient.java         # tick hook + HUD drawing
        └── mixin/
            ├── MouseMixin.java                     # intercepts your raw GLFW clicks
            └── ClientPlayNetworkHandlerMixin.java   # intercepts others' swing packets
```

## Building

This is a standard Fabric Loom project. From the `cpsmod/` folder:

```bash
# generate the Gradle wrapper once (needs internet access)
gradle wrapper --gradle-version 8.6

# then build
./gradlew build
```

The compiled mod jar will be at `build/libs/cpsmod-1.0.0.jar`.

> Note: this environment has no internet access, so I couldn't run Gradle to
> fetch dependencies and produce a jar for you. Copy this project folder to
> your own machine (with a JDK 21 installed) and run the commands above —
> Loom will download Minecraft, mappings, and Fabric API automatically on
> first build.

## Installing

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) for Minecraft 1.21.1.
2. Drop [Fabric API](https://modrinth.com/mod/fabric-api/versions) into your `.minecraft/mods` folder.
3. Copy `build/libs/cpsmod-1.0.0.jar` into the same `mods` folder.
4. Launch the Fabric profile — you should see "CPS: 0" appear top-left in-game.

## Customizing

- **Threshold** — change `THRESHOLD` in `CpsTracker.java` (default `20`).
- **Position** — change `MARGIN_X` / `MARGIN_Y` in `CpsModClient.java`.
- **Colors** — `COLOR_NORMAL`, `COLOR_WARN`, `COLOR_FLAGGED` in `CpsModClient.java`
  are standard ARGB hex ints.
- **Only count left-click** — if you only care about attack-clicking CPS
  (the usual PvP definition), change `getMaxCps()` in `CpsTracker.java` to
  just `return lastLeftCps;`.
- **Other-player threshold / idle cleanup** — `PlayerCpsTracker.java` has its
  own `WINDOW_MS` and `IDLE_CLEANUP_MS`; the flag threshold reuses
  `CpsTracker.THRESHOLD`.

## A note on the mixin method/field names

`ClientPlayNetworkHandlerMixin` targets `onEntityAnimation` and calls
`packet.getAnimationId()` / `packet.getEntity(world)` using the Yarn mapping
names I expect for 1.21.1. Yarn mappings do shift occasionally between
builds — if the project fails to compile with an "unable to locate target
method" or "cannot find symbol" error, open the generated sources in your
IDE (Loom decompiles Minecraft into `~/.gradle/caches/fabric-loom/...`) and
confirm the exact method/field names for `ClientPlayNetworkHandler` and
`EntityAnimationS2CPacket`, then adjust the mixin accordingly. I can't
compile this myself in this environment (no internet access), so treat this
piece as untested against the real mappings.

## How it works

- `MouseMixin` injects into `Mouse.onMouseButton`, the method Minecraft's
  client calls for every raw GLFW mouse event — so it sees every physical
  click, even ones consumed by GUIs.
- Every press timestamp goes into a small deque in `CpsTracker`.
- Once per client tick, timestamps older than 1000ms get dropped, and the
  deque's remaining size *is* your current CPS (a true rolling one-second
  window, not a "clicks-this-tick × 20" estimate).
- `HudRenderCallback` draws the number every frame using Fabric API's
  standard HUD layer, so it doesn't interfere with vanilla UI.
