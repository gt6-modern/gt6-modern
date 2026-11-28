# Build versions

T000 pins the initial reproducible build baseline. Do not change these versions
during unrelated tasks.

| Component | Pinned version |
|---|---:|
| Java toolchain | 21 |
| Gradle wrapper | 9.2.1 |
| Foojay toolchain resolver | 1.0.0 |
| ModDevGradle | 2.0.144 |
| Minecraft | 1.21.1 |
| NeoForge minimum compatibility baseline | 21.1.230 |
| JUnit | 5.12.2 |
| texel-core (PXL compiler; `compilePxl` drives it in process) | 0.1.0 — **upgradeable, not a baseline pin** |

`texel_version` in `gradle.properties` is a tool parameter, not part of the T000
baseline (D191). Upgrading it may change PNG bytes and must never change pixels:
bump the property, run `:neoforge:compilePxl` and `:neoforge:verifyPxl`, re-run
the PXL spec tests, and review the artifact diff only when pixels actually move.

The initial NeoForge/Gradle selections were taken from the official
`NeoForgeMDKs/MDK-1.21.1-ModDevGradle` template at commit
`b893096cab5bd133d8cb7bcdb61dc38ce285caf5` on 2026-08-16. D035 later
lowered the compile-and-test floor from 21.1.248 to the independently pinned
21.1.230 Optimized FPS baseline after the complete build and graphical client
suite passed there.

The initial remote validation environment uses Eclipse Temurin
`21.0.11+10` from:

```text
eclipse-temurin:21-jdk-jammy@sha256:55fb9bf738f5d9b4a6c01b39337e3070d3e27370dd3c478fd1d5d3cd2233c6d8
```

## Required validation

From the repository root:

```bash
./gradlew test
./gradlew build
```

`core` must contain no imports from `net.minecraft` or `net.neoforged`.

## T000 validation record

Validated on 2026-08-16 in the pinned Temurin 21 container:

- `./gradlew test`: passed.
- `./gradlew build`: passed.
- The NeoForge build resolved Minecraft 1.21.1 and produced the mod JAR.
- The packaged mod metadata requires Minecraft `[1.21.1]` and NeoForge
  `[21.1.248,)`.
- The packaged mod JAR contains the `core` JAR through Jar-in-Jar metadata.
- `core/src` contains zero Minecraft, NeoForge, Mojang, client/render, or
  optional-mod API imports.

## Minimum compatibility validation record

Validated on 2026-08-17 with NeoForge 21.1.230:

- `./gradlew test build`: passed.
- The packaged metadata requires NeoForge `[21.1.230,)`.
- Optimized FPS 3.1.23 plus GT6 Modern loaded on the real graphical client.
- The client joined the isolated server and completed the direction, steam
  input and Crusher-menu interaction suite.
- The same client path remains compatible with the newer 21.1.248 staging
  server; newer loaders are not the declared minimum.
