# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A Gradle plugin (Kotlin, `kotlin-dsl` / `java-gradle-plugin`) for Android application modules. For every **release** variant it generates two files and injects them into the APK/AAB `assets/`:

- `app_info.json` — `PackageName`, `VersionName`, `VersionCode`, `Environment` (PascalCase keys via `@SerialName` in `AppInfo.kt`; consumers depend on these names).
- `app_icon.png` — copied from the first `app_icon.png` found in the variant's source sets.

Published to Maven Central as `io.github.dadino.appinfoplugin:plugin`, plugin ID `io.github.dadino.appinfoplugin`.

## Commands

- Build: `./gradlew build`
- Compile only: `./gradlew compileKotlin`
- Publish to local Maven for testing in a consumer app: `./gradlew publishToMavenLocal`
- Publish to Maven Central: `./gradlew publishAndReleaseToMavenCentral` (vanniktech plugin; needs signing + Sonatype credentials in `~/.gradle/gradle.properties`)

There are no tests in this repo; verify changes by applying the plugin (via `mavenLocal()`) to an Android app and running `assembleRelease` / `addAppInfo<Variant>`.

## Architecture

- `AppInfoPlugin.kt` — entry point. Configures itself via `pluginManager.withPlugin("com.android.application")`, so plugin order doesn't matter; warns after evaluation if the Android **application** plugin was never applied. Uses the AGP Variant API (`ApplicationAndroidComponentsExtension.onVariants`, filtered to `buildType == "release"`) to register per-variant tasks `addAppInfo<Variant>` and `addAppIcon<Variant>` (group `AppInfo`), and wires their `outputDir` into `variant.sources.assets.addGeneratedSourceDirectory(...)` — so no explicit `dependsOn`/task hooking is needed; AGP runs them as part of asset merging.
- **Environment value**: read from product-flavor `extra` properties — `environment`, falling back to the legacy `move_store_environment`; first flavor that defines one wins, else `""`. Flavors are looked up through the DSL `ApplicationExtension`, since the Variant API doesn't expose extras.
- **Icon search order**: flavor source sets → build type → `main`, scanning assets/res/java/kotlin dirs recursively; first match wins.
- `AddAppInfoTask` / `AddAppIconTask` — abstract tasks with lazy `Property`/`ConfigurableFileCollection` inputs, keep them configuration-cache/up-to-date friendly (annotate inputs/outputs, no `project` access at execution time).

## Build/publishing notes

- Version lives in `build.gradle.kts` `ext` (`PUBLISH_VERSION`); bump it there for releases. Group/artifact IDs are also set there and consumed by `scripts/vannitech-mavencentral.gradle` (POM, signing, Central config).
- AGP is `compileOnly` (`com.android.tools.build:gradle-api`) — the consumer's AGP is used at runtime, so stick to stable public AGP APIs.
- `src/main/resources/META-INF/com.appinfoplugin.properties` looks like a leftover legacy plugin descriptor. It isn't under `META-INF/gradle-plugins/`, so Gradle ignores it. The real plugin ID is declared in the `gradlePlugin {}` block.
- Branches: work on `develop`, `master` is the release branch.
