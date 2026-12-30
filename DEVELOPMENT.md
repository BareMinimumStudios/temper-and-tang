# Development

Run the Gradle wrapper with Java 21 for Minecraft 1.20.1 and 1.21.1 or Java 25 for 26.3. Install a JDK 17 toolchain for 1.20.1. The packaging scripts need Python 3.11 or newer. Shared Kotlin rules live in `src/main/kotlin`. Integration shared by both loaders lives in `src/loaderShared/kotlin`; loader entrypoints live in their corresponding source folders.

Run `scripts/build.ps1 -Clean` or `scripts/build.sh` for tests, loader builds, resource verification and local release staging. The version catalog and target build files pin dependencies. `scripts/update-gradle.ps1` checks the official stable Gradle release and updates the wrapper with its checksum. Review and test dependency updates before committing them.

The code compiles for the loader's Kotlin runtime. Required libraries remain separate dependencies. Configuration uses validated fields and server-owned gameplay settings.

A passing server does not establish that the stations look or feel right. Check both world and focused views, ingredient slots, taking output, cancellations, interrupted connections and two-player use in a disposable world. Keep automated client runs hidden and capture only their framebuffer and game audio.

Prepare release files locally with `scripts/prepare_release.py`. Branch pushes run verification. Pushing a matching release tag publishes both loaders to all three destinations. See [verification](docs/VERIFICATION.md) and [release preparation](docs/RELEASING.md).

## Minecraft 1.20.1

For [Minecraft 1.20.1](docs/BACKPORT-1.20.1.md), run `./scripts/build.ps1 -Minecraft 1.20.1` or `bash scripts/build.sh -PminecraftTarget=1.20.1`. The verified Fabric and Forge jars go to `build/release/1.20.1`. The 1.20.1 dependency pins and resource conversions are in `legacy.gradle.kts`. Edit the source files rather than the generated copies in `build`.

## Minecraft 26.3

Run `scripts/build.ps1 -Minecraft 26.3` or `scripts/build.sh -PminecraftTarget=26.3` with Java 25. Both builds stage under `build/release/26.3`. Shared workshop rules remain in the common source tree. Version-specific sources handle registry loading, equipment, NBT, rendering and native recipe APIs.

Keep the [verification record](docs/VERIFICATION.md) with the release. EMI is configured for 1.20.1 and 1.21.1.
