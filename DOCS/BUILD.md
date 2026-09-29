<!--
Copyright (c) 2026 Zar

This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.

Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
plus this project's additional terms. Both are included in full in the
LICENSE file at the root of this repository.
-->

# Build Guide

All commands run from the repository root. Pick the section for the
operating system in use; every section lists all commands in the same
order so they can be compared side by side.

## Prerequisites (all systems)

- A JDK able to run Gradle 9.7.1. The build requests a Java 25 toolchain
  and `org.gradle.java.installations.auto-download=true` lets Gradle fetch
  it automatically when it is not installed, including ARM64 macOS.
- Compiled bytecode targets Java 25 (`options.release = 25`, UTF-8).
- Network access on the first build to resolve dependencies from
  Maven Central and `repo.papermc.io`.

## Version and artifact name (all systems)

`gradle.properties` holds `nexusVersion` and `versionSuffix`. The full
version is `nexusVersion` plus `-versionSuffix` when the suffix is not
blank (currently `0.1.0-alpha`). The distributable file is always:

    paper/build/libs/ZellysNexus-<fullVersion>.jar

Only the owner changes these fields; pull requests must not touch them.

## Windows

Wrapper: `gradlew.bat`. No `chmod` needed. PowerShell and `cmd.exe`
both work; the outputs below assume PowerShell.

1. `gradlew.bat build`
   Full build: compiles `:common` and `:paper`, runs every JUnit suite
   and assembles the jars. This is what CI runs.
2. `gradlew.bat :paper:shadowJar`
   Distributable fat jar (bundles `:common`, SnakeYAML and BCrypt; Paper
   API stays `compileOnly`). Deploy this file to a server's `plugins/`
   folder. The plain `jar` task is disabled; always use `shadowJar`.
3. `gradlew.bat test`
   Runs both test suites without assembling jars.
4. `gradlew.bat :common:test`
   Translation completeness suite only.
5. `gradlew.bat :paper:test`
   Auth, Antibot, Chat, Clans, Essentials, Inventory and ItemEdit
   service suites only.
6. `gradlew.bat :common:build`
   Full build limited to the `:common` module.
7. `gradlew.bat :paper:build`
   Full build limited to the `:paper` module. Does not produce the
   deployable file; that needs command 2.
8. `gradlew.bat :paper:runServer`
   Starts a local Paper 26.3 test server with the plugin loaded, for
   trying commands, dialogs and boot output without a separate install.
9. `gradlew.bat clean :paper:shadowJar`
   Clean plus artifact in one call: wipes every module `build/`
   directory, then builds the deployable jar. Gradle runs chained tasks
   in the order given, so `clean` first is the correct form.
   `clean build` is the equivalent when the full build with tests is
   wanted instead. Use after switching branches, dependency changes, or
   suspected stale outputs.
10. `gradlew.bat tasks --all`
    Lists every available task.
11. `gradlew.bat :paper:dependencies --configuration runtimeClasspath`
    Resolved dependency tree of the paper module, for tracing version
    conflicts or missing classes.
12. `gradlew.bat build --offline`
    Reuses only cached dependencies; fails instead of downloading.
13. `gradlew.bat build --no-daemon`
    No background Gradle daemon. Used in CI for clean logs; locally the
    daemon makes repeated builds faster, so normally omit this flag.

## Linux

Wrapper: `./gradlew`. Run `chmod +x gradlew` once if the executable bit
is missing. Commands are identical to Windows apart from the wrapper
name; same order, same effects.

1. `./gradlew build`
   Full build: compiles `:common` and `:paper`, runs every JUnit suite
   and assembles the jars. This is what CI runs.
2. `./gradlew :paper:shadowJar`
   Distributable fat jar (bundles `:common`, SnakeYAML and BCrypt; Paper
   API stays `compileOnly`). Deploy this file to a server's `plugins/`
   folder. The plain `jar` task is disabled; always use `shadowJar`.
3. `./gradlew test`
   Runs both test suites without assembling jars.
4. `./gradlew :common:test`
   Translation completeness suite only.
5. `./gradlew :paper:test`
   Auth, Antibot, Chat, Clans, Essentials, Inventory and ItemEdit
   service suites only.
6. `./gradlew :common:build`
   Full build limited to the `:common` module.
7. `./gradlew :paper:build`
   Full build limited to the `:paper` module. Does not produce the
   deployable file; that needs command 2.
8. `./gradlew :paper:runServer`
   Starts a local Paper 26.3 test server with the plugin loaded, for
   trying commands, dialogs and boot output without a separate install.
9. `./gradlew clean :paper:shadowJar`
   Clean plus artifact in one call: wipes every module `build/`
   directory, then builds the deployable jar. Gradle runs chained tasks
   in the order given, so `clean` first is the correct form.
   `clean build` is the equivalent when the full build with tests is
   wanted instead. Use after switching branches, dependency changes, or
   suspected stale outputs.
10. `./gradlew tasks --all`
    Lists every available task.
11. `./gradlew :paper:dependencies --configuration runtimeClasspath`
    Resolved dependency tree of the paper module, for tracing version
    conflicts or missing classes.
12. `./gradlew build --offline`
    Reuses only cached dependencies; fails instead of downloading.
13. `./gradlew build --no-daemon`
    No background Gradle daemon. Used in CI for clean logs; locally the
    daemon makes repeated builds faster, so normally omit this flag.

## macOS

Wrapper: `./gradlew`. Run `chmod +x gradlew` once if the executable bit
is missing. Works on Intel and Apple Silicon; the Java 25 Temurin
toolchain auto-download selects the matching architecture. Commands are
identical to Linux; same order, same effects.

1. `./gradlew build`
   Full build: compiles `:common` and `:paper`, runs every JUnit suite
   and assembles the jars. This is what CI runs.
2. `./gradlew :paper:shadowJar`
   Distributable fat jar (bundles `:common`, SnakeYAML and BCrypt; Paper
   API stays `compileOnly`). Deploy this file to a server's `plugins/`
   folder. The plain `jar` task is disabled; always use `shadowJar`.
3. `./gradlew test`
   Runs both test suites without assembling jars.
4. `./gradlew :common:test`
   Translation completeness suite only.
5. `./gradlew :paper:test`
   Auth, Antibot, Chat, Clans, Essentials, Inventory and ItemEdit
   service suites only.
6. `./gradlew :common:build`
   Full build limited to the `:common` module.
7. `./gradlew :paper:build`
   Full build limited to the `:paper` module. Does not produce the
   deployable file; that needs command 2.
8. `./gradlew :paper:runServer`
   Starts a local Paper 26.3 test server with the plugin loaded, for
   trying commands, dialogs and boot output without a separate install.
9. `./gradlew clean :paper:shadowJar`
   Clean plus artifact in one call: wipes every module `build/`
   directory, then builds the deployable jar. Gradle runs chained tasks
   in the order given, so `clean` first is the correct form.
   `clean build` is the equivalent when the full build with tests is
   wanted instead. Use after switching branches, dependency changes, or
   suspected stale outputs.
10. `./gradlew tasks --all`
    Lists every available task.
11. `./gradlew :paper:dependencies --configuration runtimeClasspath`
    Resolved dependency tree of the paper module, for tracing version
    conflicts or missing classes.
12. `./gradlew build --offline`
    Reuses only cached dependencies; fails instead of downloading.
13. `./gradlew build --no-daemon`
    No background Gradle daemon. Used in CI for clean logs; locally the
    daemon makes repeated builds faster, so normally omit this flag.

## Outputs (all systems)

- Deployable jar: `paper/build/libs/ZellysNexus-<fullVersion>.jar`.
- Test reports: `common/build/reports/tests/test/` and
  `paper/build/reports/tests/test/`.
- Never commit the `build/` directories; they are ignored.

## What automation runs (all systems)

- `nexus.yml` Build and Test: `build`, uploads the shadow jar and the
  version report, uploads test reports only on failure.
- `nexus.yml` Dependency Audit: `audit_dependencies.py` against
  `gradle.properties` and the declared Minecraft range.
- `nexus.yml` Create Release: `:paper:shadowJar`, attaches the jar to
  the GitHub release.
- `nexus.yml` Publish Artifacts: `:paper:shadowJar`, retains the jar 30
  days as a workflow artifact.
