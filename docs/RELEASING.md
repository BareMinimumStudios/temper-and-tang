# Prepare a release

These packaging and publishing steps cover 1.21.1 and 26.3. The [1.20.1 Fabric and Forge backport](BACKPORT-1.20.1.md) currently builds locally only. It is outside the publication workflow.

1. Review the version and release notes.
2. Run `scripts/build.ps1 -Minecraft 1.21.1` or `scripts/build.sh -PminecraftTarget=1.21.1` with Java 21. For 26.3, use `-Minecraft 26.3` or `-PminecraftTarget=26.3` with Java 25.
3. Check both servers and clients, with optional integrations present and absent. Include recipe reload, saved equipment, cancellation and simultaneous station use when their code changes.
4. Review the staged JARs in `build/release/<minecraft version>`, their manifest and SHA-256 sums.
5. Check the README and page copy against the current screenshots and behavior.
6. Keep code and artwork credits with the distribution.

Use `docs/MOD_PAGE.md` for both Modrinth and CurseForge. The banner/icon are in `docs/branding`, and actual gameplay captures are in `docs/images`. Upload the media to the chosen platform or use the committed raw media URLs after pushing the files.

Publishing and pushing are separate actions. Keep tokens outside the repository. The workflow can prepare a draft release when explicitly requested; local staging never publishes by itself.

## Review package

After staging the release, set `TEMPER_MINECRAFT_TARGET` to the Minecraft version you just built and run `python scripts/prepare_review.py`. It bundles both verified loader builds, documentation, branding, screenshots and the completed showcase when available into `build/review/<minecraft version>/<version>`. The ZIP includes checksums and the source commit. It does not install, upload or publish anything.

## GitHub, Modrinth, and CurseForge

The **Build and publish** workflow is manual. Run it once per Minecraft version. The publishing script dispatches the workflow on remote `main`, so confirm it contains the intended commit before dispatching. Select **prepare** to build, test and stage both loader JARs for the selected Minecraft version as a GitHub Actions artifact. To upload, select GitHub, Modrinth, CurseForge, or all three. Choose the Minecraft version, release channel and storefront loader. Storefront versions use `<mod version>+<minecraft version>-<loader>`. GitHub publishes a single `v<mod version>+<minecraft version>` release with both jars, like the other studio projects. It uses the built-in GitHub Actions token. Leaving the channel at **beta** marks the files as playtest builds. Use the destination and loader filters to retry only failed uploads.

- Modrinth project slug is `temper-and-tang`. Set the `MODRINTH_TOKEN` Actions secret before uploading there.
- CurseForge project ID is `1834462`. Set the `CURSEFORGE_TOKEN` Actions secret before uploading there.
- Set `mod_version` in `gradle.properties` and update `RELEASE_NOTES.md` and add a matching section in `CHANGELOG.md` before dispatching a new version. Both storefronts receive that changelog section and use the version format `<mod version>+<minecraft version>-<loader>`.

The commands below start remote workflows. Use them only after pushing the reviewed commit. The first example prepares files without uploading a release. The other two examples publish both loaders as stable releases for each Minecraft version.

```powershell
.\scripts\publish.ps1 -Minecraft 1.21.1 -Target prepare
.\scripts\publish.ps1 -Minecraft 1.21.1 -Target all -Channel release -Upload
.\scripts\publish.ps1 -Minecraft 26.3 -Target all -Channel release -Upload
```
