# Radion Client

A client-side Minecraft mod maintained for three Minecraft versions in a single
project using [Stonecutter](https://stonecutter.kikugie.dev/) and
[Fabric Loom](https://github.com/FabricMC/fabric-loom).

| Minecraft | Platform          | Java | Mappings        | Language | Loom variant          |
|-----------|-------------------|------|-----------------|----------|-----------------------|
| 1.8.9     | Legacy Fabric     | 8    | Legacy Yarn     | Java     | fabric-loom-remap 1.16 |
| 1.21.11   | Fabric            | 21   | Mojang official | Kotlin   | fabric-loom 1.20.2     |
| 26.3      | Fabric            | 25   | Mojang official | Kotlin   | fabric-loom 1.20.2     |

The mod is client-only (`environment: "client"`) and initializes through the
`dev.radion.client.RadionClient` client entrypoint. The entrypoint is written in
Kotlin for modern versions and in Java (same fully-qualified class name) for
1.8.9, because Fabric Language Kotlin does not support Legacy Fabric.

## Features

* **Custom window title** - the window and taskbar show
  `Radion Client <Minecraft version> v<client version>` (for example
  `Radion Client 1.8.9 v1.0.0`) on all three targets. On modern versions the
  title is set when the client has started; on 1.8.9 it is set through LWJGL
  and re-asserted briefly while the game starts up.
* **Custom window icon** - the window and taskbar icon is the mod icon
  (`icon.png`, 64x64) on all three targets. On 1.8.9 the icon is set via
  `Display.setIcon` (LWJGL2, 16x16 and 32x32 RGBA); on 1.21.11 via
  `glfwSetWindowIcon` (GLFW); on 26.3 via `SDL_SetWindowIcon` (SDL). The
  mod icon is also declared in `fabric.mod.json` (`"icon": "icon.png"`), so
  the launcher and mod menus display it as well.
* **Discord Rich Presence** (optional) - shows the Minecraft version, the
  client version and a play timestamp in Discord. Fully configurable through
  `config/radion-client.properties` (created with the defaults below on the
  first run). If Discord is not running, or the native libraries cannot be
  loaded, the presence is skipped and the game keeps running - this feature
  can never crash Minecraft.

## Configuration

`config/radion-client.properties` (created automatically on first run):

| Key                    | Default                                  | Meaning                                             |
|------------------------|------------------------------------------|-----------------------------------------------------|
| `rpc.enabled`          | `true`                                   | Set to `false` to disable Rich Presence entirely.   |
| `rpc.clientId`         | `1581950732846895156`                    | Discord application ID.                             |
| `rpc.details`          | `Minecraft {minecraft}`                  | First line of the presence.                         |
| `rpc.state`            | `Radion Client v{version}`               | Second line of the presence.                        |
| `rpc.largeImageKey`    | `radion`                                 | Large image asset key.                              |
| `rpc.largeImageText`   | `Radion Client v{version}`               | Hover text of the large image.                      |
| `rpc.smallImageKey`    | `minecraft`                              | Small image asset key.                              |
| `rpc.smallImageText`   | `Minecraft {minecraft}`                  | Hover text of the small image.                      |
| `rpc.showElapsedTime`  | `true`                                   | Show how long the game has been running.            |

`{minecraft}` is replaced with the Minecraft version of the build and
`{version}` with the Radion Client version. Blank values in the file fall
back to the defaults above.

## Requirements

* **JDK 21** - `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot`
* **JDK 25** - `C:\Program Files\Eclipse Adoptium\jdk-25.0.5.8-hotspot`
  Also used as the **Gradle daemon JVM** (`org.gradle.java.home` in
  `gradle.properties`): Stonecutter 0.10's plugin is compiled for Java 25 and
  cannot run on a Java 21 daemon. This only affects the JVM that runs Gradle;
  per-version compilation still uses the toolchains below.
* **JDK 8** (Temurin) - used by the 1.8.9 build. Installed under
  `%USERPROFILE%\.jdks\` and registered through
  `org.gradle.java.installations.paths` in `gradle.properties`.
  If it is missing, the foojay resolver plugin downloads it automatically.
* No other setup: the Gradle wrapper (Gradle 9.9.1) downloads everything else.

## Setup

1. Make sure the three JDKs above are available (see Requirements).
2. Open this folder in your IDE and let it import the Gradle project, or work
   from the command line with `gradlew`/`gradlew.bat`.

## Building

All versions:

```
gradlew build
```

A single version:

```
gradlew :1.8.9:build
gradlew :1.21.11:build
gradlew :26.3:build
```

Jars are written to `versions/<version>/build/libs/`. To collect the jars of
all versions into one place:

```
gradlew buildAndCollect
```

Results end up in `build/libs/1.0.0/`.

The Discord RPC libraries (java-discord-rpc, the discord-rpc native
binaries and JNA) are resolved from JitPack and Maven Central and merged
into every mod jar - fabric-loader ignores nested jars that do not contain
a `fabric.mod.json`, so they cannot be shipped with `include`.

## Dev run configs

Loom generates a `runClient` task for every version:

```
gradlew :1.8.9:runClient
gradlew :1.21.11:runClient
gradlew :26.3:runClient
```

Each version keeps its own run directory under `versions/<version>/run/`.

## Stonecutter

`src/` always contains the sources of the *active* version (26.3). Version
selection happens through `//? if` comments and `/*$ ...*/` swaps that are
processed when the active version changes:

```
gradlew "Set active project to 1.8.9"    # switch src/ to 1.8.9
gradlew "Set active project to 1.21.11"  # switch src/ to 1.21.11
gradlew "Set active project to 26.3"     # switch src/ to 26.3
gradlew "Reset active project"           # back to the committed (VCS) version
```

Per-version configuration (Loom version, Fabric Loader, Fabric API, ...) lives
in `stonecutter.properties.toml`. The build logic for all versions lives in a
single `build.gradle.kts`; version-specific branches are guarded by
`sc.current.parsed`.

## Project layout

```
settings.gradle.kts            Stonecutter version list + plugin repositories
stonecutter.gradle.kts         Active version + preprocessor parameters
stonecutter.properties.toml    Per-version properties (loader, API, loom, ...)
build.gradle.kts               Shared build script for every version
src/main/kotlin/...            Kotlin entrypoint (1.21.11, 26.3)
src/main/java/...              Java entrypoint (1.8.9 only)
src/main/java/.../WindowIcons.java  Shared icon loader (PNG to RGBA, all versions)
src/main/java/.../rpc/         Shared Discord RPC helper (all versions)
src/main/resources/fabric.mod.json  Mod metadata (expanded per version)
src/main/resources/icon.png    Mod/window icon (64x64, shared by all versions)
versions/<version>/            Per-version project directories (created by Gradle)
```
