# Prepare a release

Use Python 3.11 or newer. Each target produces two jars, one per loader. Use the Gradle JDK to build and the game Java version to run Minecraft.

| Minecraft | Loaders | Gradle JDK | Game Java |
| --- | --- | --- | --- |
| 1.20.1 | Fabric and Forge | 21 with a JDK 17 toolchain | 17 |
| 1.21.1 | Fabric and NeoForge | 21 | 21 |
| 26.3 | Fabric and NeoForge | 25 | 25 |

For [1.20.1](BACKPORT-1.20.1.md), set `JAVA_HOME` to JDK 21. If Gradle cannot find JDK 17, set `JAVA_HOME_17_X64` to its installation directory. The workflows install both.

1. Review the version and release notes.
2. Run `./scripts/build.ps1 -Minecraft 1.20.1 -Clean` in PowerShell or `bash scripts/build.sh -PminecraftTarget=1.20.1` in Bash. Substitute the target from the table. Use separate checkouts for simultaneous builds. A clean build removes earlier staged files from that checkout.
3. Check both servers and clients, with optional integrations present and absent. Include recipe reload, saved equipment, cancellation and simultaneous station use when their code changes.
4. Review the staged JARs in `build/release/<minecraft version>`, their manifest and SHA-256 sums.
5. Check the README and page copy against the current screenshots and behavior.
6. Keep code and artwork credits with the distribution.

Use `docs/MOD_PAGE.md` for both Modrinth and CurseForge. The banner/icon are in `docs/branding`, and actual gameplay captures are in `docs/images`. Upload the media to the chosen platform or use the committed raw media URLs after pushing the files.

Publishing and pushing are separate actions. Keep tokens outside the repository. The workflow can prepare a draft release when explicitly requested; local staging never publishes by itself.

## Review package

After staging the release, set `TEMPER_MINECRAFT_TARGET` to the Minecraft version you just built and run `python scripts/prepare_review.py`. It bundles both verified loader builds, documentation, branding, screenshots and the completed showcase when available into `build/review/<minecraft version>/<version>`. The ZIP includes checksums and the source commit. It does not install, upload or publish anything.

## GitHub, Modrinth, and CurseForge

The **Build and publish** workflow is manual. Start one run per Minecraft version. All three versions can run in parallel. Drafts and uploads for the same Minecraft version share a queue, so retries wait their turn. Check the pending runs before retrying to avoid duplicate uploads. The publishing script dispatches the workflow on remote `main`, so confirm it contains the intended commit before dispatching. Select **prepare** to build, test and stage both loader JARs for the selected Minecraft version as a GitHub Actions artifact. To upload, select GitHub, Modrinth, CurseForge, or all three. Choose the Minecraft version, release channel and storefront loader. Storefront versions use `<mod version>+<minecraft version>-<loader>`. GitHub publishes a single `v<mod version>+<minecraft version>` release with both jars, like the other studio projects. It uses the built-in GitHub Actions token. Leaving the channel at **beta** marks the files as playtest builds. Use the destination and loader filters to retry only failed uploads. Select `all` for both loaders, `fabric` for any version, `forge` only for 1.20.1 or `neoforge` only for 1.21.1 and 26.3. Invalid combinations stop before publication.

- Modrinth project slug is `temper-and-tang`. Set the `MODRINTH_TOKEN` Actions secret before uploading there.
- CurseForge project ID is `1834462`. Set the `CURSEFORGE_TOKEN` Actions secret before uploading there.
- Set `mod_version` in `gradle.properties` and update `RELEASE_NOTES.md` and add a matching section in `CHANGELOG.md` before dispatching a new version. Group version-specific changes under `### Minecraft 1.20.1` or `### Minecraft 1.21.1 and 26.3`. Other third-level sections are shared. Both storefronts receive the filtered changelog and use the version format `<mod version>+<minecraft version>-<loader>`.

Use `-WhatIf` to validate a selection locally without contacting GitHub. For example, this previews a Forge-only Modrinth upload.

```powershell
.\scripts\publish.ps1 -Minecraft 1.20.1 -Loader forge -Target modrinth -Channel release -Upload -WhatIf
```

The following commands start remote workflows. Run them only after pushing the reviewed commit. The first prepares files. The others publish stable releases.

```powershell
.\scripts\publish.ps1 -Minecraft 1.20.1 -Target prepare
.\scripts\publish.ps1 -Minecraft 1.20.1 -Target all -Channel release -Upload
.\scripts\publish.ps1 -Minecraft 1.21.1 -Target all -Channel release -Upload
.\scripts\publish.ps1 -Minecraft 26.3 -Target all -Channel release -Upload
```
