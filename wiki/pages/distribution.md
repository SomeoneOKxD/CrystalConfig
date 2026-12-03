---
layout: default
title: JitPack artifact
description: Official CrystalConfig JitPack coordinates, Maven Local development, and published artifact details for downstream mods.
---

# JitPack artifact

CrystalConfig is consumed from the official repository only:

```text
https://github.com/SomeoneOKxD/CrystalConfig
```

For public releases, do not use forked repositories, mirrored repositories, copied repositories, alternate Maven repositories, or alternate JitPack coordinates. For local development against the official checkout, use the opt-in Maven Local workflow below.

## Official coordinate

```kotlin
repositories {
    maven("https://jitpack.io")
}

dependencies {
    // Choose the artifact matching the consuming Minecraft version.
    implementation("com.github.SomeoneOKxD.CrystalConfig:CrystalConfig-26.1:<version>")
    // implementation("com.github.SomeoneOKxD.CrystalConfig:CrystalConfig-26.2:<version>")
    // implementation("com.github.SomeoneOKxD.CrystalConfig:CrystalConfig-26.3:<version>")
}
```

Replace `<version>` with an official release tag from `SomeoneOKxD/CrystalConfig`, for example `v1.4`. The unqualified `CrystalConfig:<version>` artifact remains an alias for the 26.1 build.

## What the dependency resolves to

The official JitPack publication exposes one Maven artifact per Stonecutter Minecraft node.

| Artifact id | Purpose |
|---|---|
| `CrystalConfig-26.1` | Fabric mod jar for Minecraft 26.1 |
| `CrystalConfig-26.2` | Fabric mod jar for Minecraft 26.2 |
| `CrystalConfig-26.3` | Fabric mod jar for Minecraft 26.3 |
| `CrystalConfig` | Compatibility alias for the Minecraft 26.1 artifact |

Each publication also includes a combined `-sources.jar` for IDE navigation.

The main jar is the project's shaded Fabric mod jar. It contains the Minecraft integration module plus the internal `core`, `bridge-minecraft`, and `render-api` code. There is no remap jar in this project.

## Local development with Maven Local

To test changes to CrystalConfig in another mod without pushing a release tag or waiting for JitPack, publish from the official CrystalConfig checkout:

```bash
./gradlew publishModToMavenLocal
```

On Windows PowerShell, use `.\gradlew.bat publishModToMavenLocal`.

This publishes the shaded mod jars and combined sources jars for all supported Minecraft versions under the same coordinates used by JitPack. Local publications use the version `v<mod_version>` from CrystalConfig's `gradle.properties`.

For example, with `mod_version=1.5`:

```text
com.github.SomeoneOKxD.CrystalConfig:CrystalConfig-26.1:v1.5
com.github.SomeoneOKxD.CrystalConfig:CrystalConfig-26.2:v1.5
com.github.SomeoneOKxD.CrystalConfig:CrystalConfig-26.3:v1.5
com.github.SomeoneOKxD:CrystalConfig:v1.5
```

The last coordinate is the 26.1 compatibility alias. The old local-only `dev.someoneok:crystal-config-<minecraft_version>:<mod_version>` coordinates are no longer published; existing copies under those coordinates are not automatically removed.

In the consuming mod, keep your normal dependency declaration and add a group-filtered, opt-in `mavenLocal()` repository before JitPack:

```kotlin
repositories {
    // Keep your existing Fabric/Maven repositories.
    if (providers.gradleProperty("useLocalCrystalConfig").orNull == "true") {
        mavenLocal {
            content {
                includeGroup("com.github.SomeoneOKxD.CrystalConfig")
                includeModule("com.github.SomeoneOKxD", "CrystalConfig")
            }
        }
    }
    maven("https://jitpack.io")
}
```

If dependency repositories are declared in `settings.gradle.kts`, place the local repository there instead. The consuming mod's dependency version must match `v<mod_version>` in the CrystalConfig checkout, including the `v` prefix. This also applies to a dependency used by your existing shading configuration.

After publishing locally, rebuild the consuming mod:

```bash
./gradlew clean build -PuseLocalCrystalConfig=true --refresh-dependencies
```

On Windows PowerShell:

```powershell
.\gradlew.bat clean build -PuseLocalCrystalConfig=true --refresh-dependencies
```

Republish CrystalConfig and rebuild the consuming mod after making changes. Omit `-PuseLocalCrystalConfig=true` for public release builds so they continue to resolve the official JitPack release. Do not use Maven Local as a public distribution channel.

## Checking bundled font assets

The current CrystalConfig runtime jar ships two generated MSDF font assets:

```text
assets/crystalconfig/msdf/shared.json
assets/crystalconfig/textures/msdf/shared.png
```

The raw TTFs, charsets, generation tools and obsolete per-face atlases are not shipped. The PNG is losslessly compressed and kerning metadata is compacted without removing glyphs or changing positioning. The combined sources jar also omits generated font assets.

If you shade CrystalConfig into another mod and the new Unicode symbols are missing, inspect the **actual resulting mod jar**, not just the CrystalConfig build output:

```powershell
jar tf "path/to/your-mod.jar" | Select-String "assets/crystalconfig/(msdf|textures/msdf)/"
```

For a directly shaded copy of the current renderer, the listing should contain the two shared assets above, not the old `regular.json`, `fallback-symbols.json`, or separate per-face PNGs. If you use an older bundled copy, update the dependency and rebuild. For a separately installed CrystalConfig mod, inspect that mod's jar instead.

Resource packs overriding the font atlas must supply the matching shared PNG and JSON together in the same pack. Legacy per-face atlas overrides are no longer supported.

## Runtime dependency

If your mod requires CrystalConfig at runtime, declare the mod id in `fabric.mod.json`:

```json
{
  "depends": {
    "crystalconfig": ">=1.0"
  }
}
```

For Minecraft 26.1+, use `implementation(...)` with Fabric Loom's no-remap plugin; `modImplementation(...)` is for older remapping-based Loom projects. Do not document or rely on fork-published CrystalConfig artifacts.


## Release tags

Official release tags use this format:

```text
v<mod_version>
```

Example:

```text
v1.4
```

Each release tag provides the 26.1, 26.2, and 26.3 builds. Pushes to `main` or `master` build and verify them; an official tag and GitHub release are created only by a manual workflow dispatch after all three versions pass runtime UI/shader testing. Bump `mod_version` in `gradle.properties` before publishing a new release.


> If this version was already released before the JitPack module-name fix, rerun the build workflow manually with `force_recreate_release` enabled, or publish a bumped version.
