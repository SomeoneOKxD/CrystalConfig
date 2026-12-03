---
layout: default
title: Add CrystalConfig to your mod
description: Official JitPack dependency, optional Maven Local development, and Fabric metadata setup for using CrystalConfig from another mod.
---

# Add CrystalConfig to your mod

CrystalConfig is exposed as a Fabric client mod with id `crystalconfig`.

Use the official repository only:

```text
https://github.com/SomeoneOKxD/CrystalConfig
```

The official JitPack artifacts are version-qualified:

```text
com.github.SomeoneOKxD.CrystalConfig:CrystalConfig-26.1:<version>
com.github.SomeoneOKxD.CrystalConfig:CrystalConfig-26.2:<version>
com.github.SomeoneOKxD.CrystalConfig:CrystalConfig-26.3:<version>
```

Replace `<version>` with an official release tag from `SomeoneOKxD/CrystalConfig`, for example `v1.4`, and choose the artifact matching your Minecraft version. The unqualified `CrystalConfig:<version>` coordinate remains a compatibility alias for Minecraft 26.1. For public releases, do not use forked repositories, mirrored repositories, alternate Maven repositories, or alternate JitPack coordinates.

The project targets Minecraft `26.1`, `26.2`, and `26.3`. CrystalConfig requires Fabric Loader `0.18.5` or newer on 26.1 and `0.19.5` or newer on 26.2/26.3.

## Gradle dependency

Add JitPack after your normal Fabric/Maven repositories:

```kotlin
repositories {
    maven("https://maven.fabricmc.net/")
    mavenCentral()
    maven("https://jitpack.io")
}
```

Depend on the official Fabric mod artifact:

```kotlin
dependencies {
    implementation("com.github.SomeoneOKxD.CrystalConfig:CrystalConfig-26.1:<version>")
    // Or CrystalConfig-26.2 / CrystalConfig-26.3 for those Minecraft versions.
}
```

For Minecraft 26.1+, use `implementation(...)` with Fabric Loom's no-remap plugin. The older `modImplementation(...)` convention applies to remapping-based projects.

## Testing a local CrystalConfig build

When developing CrystalConfig itself or testing an unpublished change, `publishModToMavenLocal` publishes the same Maven coordinates as JitPack, including the `v` version prefix. There is no need to change your dependency declaration or create a release tag.

Follow [Local development with Maven Local]({{ '/pages/distribution/' | relative_url }}#local-development-with-maven-local) to opt in to local resolution in your consuming Gradle build. Keep official JitPack resolution as the default for public releases.

## Fabric metadata

When CrystalConfig is required at runtime, add it to your `fabric.mod.json`:

```json
{
  "depends": {
    "fabricloader": ">=0.18.5",
    "minecraft": "~26.1",
    "crystalconfig": ">=1.0"
  }
}
```

If the config screen is client-only, keep your own screen-opening code in a client initializer or client-only integration class.

## Client initializer

You do not need to initialize the normal builder API. If you use Minecraft-specific AutoConfig annotations such as `@ConfigSound`, register the Minecraft extension before building any AutoConfig models:

```java
package com.example.mymod.client;

import dev.someoneok.crystalconfig.autoconfig.MinecraftAutoConfig;
import net.fabricmc.api.ClientModInitializer;

public final class MyModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MinecraftAutoConfig.register();
    }
}
```

The `crystalconfig` mod also calls `MinecraftAutoConfig.register()` from its own client initializer, but calling it from your mod is safe because registration is idempotent.

## Sources in IDEs

The official JitPack publication attaches a combined sources jar containing `crystal-config`, `core`, `bridge-minecraft`, and `render-api` sources. Gradle-aware IDEs can use that sources jar for navigation when dependency sources are downloaded.

## What to import

For most screens:

```java
import dev.someoneok.crystalconfig.config.ConfigScreenBuilder;
import dev.someoneok.crystalconfig.config.ConfigUiSettings;
import dev.someoneok.crystalconfig.persistence.GsonConfigStore;
import dev.someoneok.crystalconfig.render.ConfigScreen;
import dev.someoneok.crystalconfig.state.MutableState;
import dev.someoneok.crystalconfig.theme.ThemePresets;
import dev.someoneok.crystalconfig.ui.UiRoot;
```

For annotation-driven screens:

```java
import dev.someoneok.crystalconfig.autoconfig.AutoConfig;
import dev.someoneok.crystalconfig.autoconfig.ConfigCategory;
import dev.someoneok.crystalconfig.autoconfig.ConfigSlider;
import dev.someoneok.crystalconfig.autoconfig.ConfigToggle;
```


> If this version was already released before the JitPack module-name fix, rerun the build workflow manually with `force_recreate_release` enabled, or publish a bumped version.
