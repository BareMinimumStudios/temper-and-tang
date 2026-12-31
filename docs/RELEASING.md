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

Local staging never publishes anything. Keep tokens outside the repository. A branch push runs verification. Pushing a matching release tag publishes the selected version.

## Review package

After staging the release, set `TEMPER_MINECRAFT_TARGET` to the Minecraft version you just built and run `python scripts/prepare_review.py`. It bundles both verified loader builds, documentation, branding, screenshots and the completed showcase when available into `build/review/<minecraft version>/<version>`. The ZIP includes checksums and the source commit. It does not install, upload or publish anything.

## GitHub, Modrinth, and CurseForge

**Build and verify** checks all three Minecraft versions on branch pushes and pull requests. For a manual run, choose one Minecraft version or **all**. Each version builds both loaders and uploads its own verified artifact. A failure in one version leaves the others running.

**Prepare or publish** calls the same build for one Minecraft version. The default **prepare** creates the Actions artifact without publishing. Use it to review the two JARs, changelog and checksums. This replaces the separate **Prepare release** workflow. For a private GitHub draft, attach those files to a draft in the GitHub Releases editor.

### Publishing queues

Start one run per Minecraft version. The three versions can run in parallel. Manual runs and release tags for the same Minecraft version share one queue, including prepare runs and individual loader retries. GitHub can keep up to 100 runs waiting per queue with [queue: max](https://docs.github.com/en/actions/reference/workflows-and-actions/workflow-syntax#example-queueing-multiple-pending-runs). Check pending runs before retrying. A queued duplicate can still publish twice.

### Choose one release trigger

- **Manual release** — Choose the intended commit, Minecraft version and destination. The channel defaults to **release**. Choose **alpha** or **beta** for a playtest. GitHub gets both JARs in one release. Modrinth and CurseForge get a separate file for each loader, such as `0.10.6+1.20.1-forge`. On a partial failure, retry only the failed destination and storefront loader at the same commit.
- **Tag push** — A matching tag such as `v0.10.6+1.20.1`, `v0.10.6+1.21.1` or `v0.10.6+26.3` publishes both loaders as a stable release on GitHub, Modrinth and CurseForge. A plain `v0.10.6` tag selects 1.21.1. The version must match `mod_version`. A tag deletion skips the release jobs.

The PowerShell helper dispatches `publish.yml` on remote `main`. Confirm it contains the intended commit first. Select `all` for both loaders, `fabric` for any version, `forge` for 1.20.1 or `neoforge` for 1.21.1 and 26.3.

- Modrinth project slug is `temper-and-tang`. Set the `MODRINTH_TOKEN` Actions secret before uploading there.
- CurseForge project ID is `1834462`. Set the `CURSEFORGE_TOKEN` Actions secret before uploading there.
- Set `mod_version` in `gradle.properties` and update `RELEASE_NOTES.md` and add a matching section in `CHANGELOG.md` before dispatching a new version. Group version-specific changes under `### Minecraft 1.20.1` or `### Minecraft 1.21.1 and 26.3`. Other third-level sections are shared. Both storefronts receive the filtered changelog.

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
