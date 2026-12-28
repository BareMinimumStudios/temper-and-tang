# Install Temper & Tang

Match the loader to your Minecraft version. Put the build for your Minecraft version and loader in `mods` on the server and each client.

- Minecraft 1.20.1 uses Java 17 with Fabric or Forge (local backport).
- Minecraft 1.21.1 uses Java 21 with Fabric or NeoForge.
- Minecraft 26.3 uses Java 25 with Fabric or NeoForge.

### Minecraft 1.20.1 dependencies

The [backport](BACKPORT-1.20.1.md) is in local testing. Start a separate instance and a fresh world. Never open a newer save in 1.20.1.

| Install on | Tested libraries |
| --- | --- |
| Both loaders | Diegesis 1.0.0-beta.35, Fzzy Config 0.7.7, Ranged Weapon API 2.3.4 |
| Fabric Loader 0.20.1 | Fabric API 0.92.12, Fabric Language Kotlin 1.14.2, Trinkets 3.7.2 |
| Forge 47.4.20 | Kotlin for Forge 4.13.0, Curios 5.14.1 |

### Minecraft 1.21.1 dependencies

| Library | Tested 1.21.1 build |
| --- | --- |
| [Ranged Weapon API](https://modrinth.com/mod/ranged-weapon-api) | 3.0.0+1.21.1, both loaders |
| [Trinkets](https://modrinth.com/mod/trinkets) | 3.10.0, Fabric only |
| [Curios API](https://modrinth.com/mod/curios) | 9.6.1+1.21.1, NeoForge only |
| Diegesis | 1.0.0-beta.32, matching your loader |
| Fzzy Config | 0.7.7+1.21 on Fabric and 0.7.7+fix1+1.21+neoforge on NeoForge |
| Fabric Loader | 0.20.1, Fabric only |
| Fabric API | 0.116.18 for 1.21.1, Fabric only |
| Fabric Language Kotlin | 1.14.2+kotlin.2.4.21, Fabric only |
| Kotlin for Forge | 5.13.0, NeoForge only |

These libraries install separately. The table lists the versions used in the tests. For multiplayer, install matching versions of each library on the server and clients. Recipe viewers and additional equipment integrations are optional. Use the same workshop version and server settings across the group.

Tin and silver ore generate in new Overworld chunks. Existing chunks keep their terrain. The [workshop guide](THERMAL_WORKSHOP.md) walks through the first metal and station recipes.

### Minecraft 26.3 dependencies

| Library | Tested build |
| --- | --- |
| [Ranged Weapon API](https://modrinth.com/mod/ranged-weapon-api) | 4.0.0+26.3, both loaders |
| [Trinkets Updated](https://modrinth.com/mod/trinkets-updated) | 4.2.1+26.3, Fabric only |
| [Curios API](https://modrinth.com/mod/curios) | 17.0.2+26.3, NeoForge only |
| Diegesis | 1.0.0-beta.31, matching your loader |
| Fzzy Config | 0.7.7+fix3+26.3, matching your loader |
| Fabric Loader | 0.19.5 |
| Fabric API | 0.170.0+26.3 |
| Fabric Language Kotlin | 1.14.4+kotlin.2.5.0 |
| NeoForge | 26.3.0.115 |
| Kotlin for Forge | 6.5.0 |

Workshop progression was verified with required dependencies on both 26.3 loaders. Optional integrations depend on an available build for your game version.
