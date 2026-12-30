import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import net.msrandom.stubs.GenerateStubApi
import org.jetbrains.kotlin.buildtools.api.ExperimentalBuildToolsApi
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
plugins {
    `maven-publish`
    kotlin("jvm") version libs.versions.kotlin
    alias(libs.plugins.cloche)

}
val minecraftTarget = "1.20.1"
val targetSuffix = "1201"
val javaVersion = 17
val fabricLoaderVersion = libs.versions.fabric.loader.get()
val fabricApiVersion = "0.92.12+1.20.1"
val fabricKotlinVersion = "1.13.7+kotlin.2.2.21"
val forgeVersion = "47.4.20"
val kotlinForForgeVersion = "4.13.0"
group = providers.gradleProperty("maven_group").get()
version = providers.gradleProperty("mod_version").get()
repositories {
    cloche.librariesMinecraft()
    mavenCentral()
    maven("https://maven.ladysnake.org/releases") { content { includeGroup("dev.onyxstudios.cardinal-components-api") } }
    cloche { main(); mavenFabric(); mavenForge() }
    maven("https://thedarkcolour.github.io/KotlinForForge/") { content { includeGroup("thedarkcolour") } }
    maven("https://maven.fzzyhmstrs.me/")
    maven("https://api.modrinth.com/maven") { content { includeGroup("maven.modrinth") } }
}
cloche {
    metadata {
        modId = "temperandtang"
        name = "Temper & Tang"
        icon = "assets/temperandtang/icon.png"
        description = "Standalone medieval blacksmithing, skill-influenced equipment quality, and hands-on forging."
        license = "BML-1.1"
        author("Bare Minimum Studios")
        contributor("pokesmells")
        url = "https://github.com/BareMinimumStudios/temper-and-tang"
        sources = "https://github.com/BareMinimumStudios/temper-and-tang"
        issues = "https://github.com/BareMinimumStudios/temper-and-tang/issues"
        dependencies {
            dependency { modId = "minecraft"; version { start = minecraftTarget; end = "1.20.2"; endExclusive = true } }
        }
    }
    common {
        mappings { official() }
        mixins.from("src/1.20.1/resources/temperandtang.mixins.json")
        sourceSet.resources.exclude("temperandtang.mixins.json")
    }
    fabric("fabric:$minecraftTarget") {
        sourceSet.resources.srcDir("src/fabric/resources")
        minecraftVersion = minecraftTarget
        loaderVersion = fabricLoaderVersion
        includedClient()
        runs { server(); client() }
        dependencies {
            fabricApi(fabricApiVersion.substringBefore('+'))
            modImplementation("net.fabricmc:fabric-language-kotlin:$fabricKotlinVersion")
            modImplementation("maven.modrinth:fzzy-config:JHYH0fYB")
            modImplementation("maven.modrinth:diegesis-api:GSUWDjJn")
            modImplementation("maven.modrinth:trinkets:AHxQGtuC")
            modImplementation("maven.modrinth:ranged-weapon-api:7VQ4OHzQ")
            modCompileOnly("dev.onyxstudios.cardinal-components-api:cardinal-components-base:5.2.0")
            modCompileOnly("maven.modrinth:emi:YbXDHf8W")
            modCompileOnly("maven.modrinth:jade:ahavHbAT")
            modCompileOnly("maven.modrinth:jei:XgC44Ayp")
            compileOnly("net.peanuuutz.tomlkt:tomlkt-jvm:0.3.7") { isTransitive = false }
            compileOnly(libs.mixinextras)
        }
        metadata {
            dependencies {
                dependency { modId = "java"; version(javaVersion.toString()) }
                dependency { modId = "fabric-api"; version(fabricApiVersion) }
                dependency { modId = "fabric-language-kotlin"; version(fabricKotlinVersion) }
                dependency { modId = "fzzy_config"; version("0.7.7") }
                dependency { modId = "ranged_weapon_api"; version("2.3.4") }
                dependency { modId = "diegesis"; version("1.0.0-beta.35") }
                dependency {
                    modId = "trinkets"
                    version("3.7.1")
                }
            }
            entrypoint("emi") { value.set("com.bareminimumstudios.temperandtang.compat.viewer.TemperEmiPlugin") }
            entrypoint("jade") { value.set("com.bareminimumstudios.temperandtang.compat.TemperJadePlugin") }
            entrypoint("jei_mod_plugin") { value.set("com.bareminimumstudios.temperandtang.compat.viewer.TemperJeiPlugin") }
            entrypoint("client") {
                adapter.set("kotlin")
                value.set("com.bareminimumstudios.temperandtang.platform.TemperFabricClient")
            }
            entrypoint("main") {
                adapter.set("kotlin")
                value.set("com.bareminimumstudios.temperandtang.platform.TemperFabric")
            }
        }
    }
    forge("forge:$minecraftTarget") {
        sourceSet.resources.srcDir("src/forge/1.20.1/resources")
        minecraftVersion = minecraftTarget
        loaderVersion = forgeVersion
        runs { server(); client() }
        dependencies {
            modImplementation("thedarkcolour:kotlinforforge:$kotlinForForgeVersion")
            modImplementation("maven.modrinth:fzzy-config:53kg5uoF")
            modImplementation("maven.modrinth:diegesis-api:VMJX3d63")
            modImplementation("maven.modrinth:curios:IPQlZkz1")
            modImplementation("maven.modrinth:ranged-weapon-api:2Md2M2d5")
            modCompileOnly("maven.modrinth:emi:Axuu9I9R")
            modCompileOnly("maven.modrinth:jade:Fsg63VLw")
            modCompileOnly("maven.modrinth:jei:8v3RFqan")
            compileOnly("net.peanuuutz.tomlkt:tomlkt-jvm:0.3.7") { isTransitive = false }
            compileOnly(libs.mixinextras)
        }
        metadata {
            modLoader = "kotlinforforge"
            loaderVersion { start = kotlinForForgeVersion }
            blurLogo = false
            dependencies {
                dependency { modId = "forge"; version(forgeVersion) }
                dependency { modId = "kotlinforforge"; version(kotlinForForgeVersion) }
                dependency { modId = "fzzy_config"; version("0.7.7") }
                dependency { modId = "ranged_weapon_api"; version("2.3.4") }
                dependency { modId = "diegesis"; version("1.0.0-beta.35") }
                dependency { modId = "curios"; version("5.11.0") }
            }
        }
    }
}
configurations.matching { it.name == "apiElements" || it.name == "runtimeElements" }.configureEach {
    outgoing.capability("$group:${project.name}-server:$version")
}
tasks.matching { it.name.startsWith("accessWidenFabric1201") }.configureEach {
    dependsOn("generateFabric1201MappingsArtifact")
}
// Reuse the live station and smithing code. Keep all version-specific
// imports and legacy spelling changes out of the 1.21 and 26.3 builds.
val legacySources = tasks.register<Sync>("legacySources") {
    from("src/loaderShared/kotlin")
    into(layout.buildDirectory.dir("generated/legacySources"))
    exclude("**/CraftVerification.kt","**/ThermalVerification.kt","**/HotHandlingVerification.kt",
        "**/ProgressionVerification.kt","**/RecipeVerification.kt","**/StationVerification.kt", "**/TemperCommands.kt", "**/GearTransfer.kt", "**/WorkshopEnchantments.kt",
        "**/MiningExperienceMixin.kt","**/BowSpreadMixin.kt","**/CrossbowQualityMixin.kt","**/TechniqueEffectsMixin.kt", "**/MiningEdges.kt", "**/JewelryBonuses.kt")
    val symbols = linkedMapOf(
        // Jade 11 indexes server providers by block entity class.
        "registerBlockDataProvider(Status, SupplyWorkshopBlock::class.java)" to "registerBlockDataProvider(Status, WorkshopSupply::class.java)",
        "ConfigApi.registerAndLoadConfig(::TemperConfig)" to "loadLegacyConfig()",
        "private fun damageEntry(stack: ItemStack) = stack.workshopModifiers().modifiers().singleOrNull" to
            "private fun damageEntry(stack: ItemStack) = stack.workshopModifiers().modifiers().firstOrNull",
        "if (e == entry) builder.keepEntry(e, AttributeModifier(baseDamage" to
            "if (e.modifier().id() == baseDamage) builder.keepEntry(e, AttributeModifier(baseDamage",
        ".saveWithFullMetadata(level.registryAccess())" to ".saveWithFullMetadata()",
        ", state, saved, level.registryAccess())" to ", state, saved)",
        ".durability(256).stacksTo(1)" to ".durability(256)",
        ".durability(24).stacksTo(1)" to ".durability(24)",
        ".durability(384).stacksTo(1)" to ".durability(384)",
        "output.get(\"id\")" to "output.get(\"item\")",
        "output?.get(\"id\")" to "output?.get(\"item\")",
        "finish.specialized -> ItemStack(metalwork" to "finish == Finish.REBOUND_HEAD -> ItemStack.EMPTY; finish.specialized -> ItemStack(metalwork",
        "EquipmentSlotGroup.HAND" to "EquipmentSlotGroup.OFFHAND",
        "hurtAndBreak(1,player,EquipmentSlot.OFFHAND)" to "hurtAndBreak(1,player) { it.broadcastBreakEvent(EquipmentSlot.OFFHAND) }",
        "choices: List<EnchantmentInstance>, registry: RegistryAccess," to "choices: List<EnchantmentInstance>,",
        "ItemStack.CODEC.encodeStart(RegistryOps.create(NbtOps.INSTANCE, registries), this).getOrThrow()" to "save(CompoundTag())",
        "Items.WIND_CHARGE to Finish.REBOUND_HEAD," to "",
        "Finish.REBOUND_HEAD -> gear.item == Items.MACE" to "Finish.REBOUND_HEAD -> false",
        // Keep the shared save identifiers, but omit the unavailable mace technique
        // from Creative, the handbook, lock checks and recipe viewers.
        "finish in Finish.entries" to "finish in legacyFinishes",
        "trial_chambers/reward_ominous" to "bastion_treasure",
        "trial_chambers/reward" to "stronghold_library",
        "RecipeHolder<AlloyRecipe>" to "AlloyRecipe",
        "RecipeHolder<*>" to "Recipe<*>",
        "net.minecraft.world.entity.ai.attributes.AttributeModifier" to "com.bareminimumstudios.temperandtang.legacy.AttributeModifier",
        "net.minecraft.world.entity.ai.attributes.Attributes" to "com.bareminimumstudios.temperandtang.legacy.Attributes",
        "val attribute: Holder<Attribute>" to "val attribute: Attribute",
        "net.minecraft.core.component.DataComponents" to "com.bareminimumstudios.temperandtang.legacy.DataComponents",
        "net.minecraft.world.item.component.CustomData" to "com.bareminimumstudios.temperandtang.legacy.CustomData",
        "net.minecraft.world.item.component.ItemAttributeModifiers" to "com.bareminimumstudios.temperandtang.legacy.ItemAttributeModifiers",
        "net.minecraft.world.item.component.ItemLore" to "com.bareminimumstudios.temperandtang.legacy.ItemLore",
        "import net.minecraft.world.item.crafting.RecipeHolder" to "",
        "net.minecraft.world.item.crafting.SingleRecipeInput" to "com.bareminimumstudios.temperandtang.legacy.SingleRecipeInput",
        "net.minecraft.world.entity.EquipmentSlotGroup" to "com.bareminimumstudios.temperandtang.legacy.EquipmentSlotGroup",
        "ResourceLocation.fromNamespaceAndPath(" to "ResourceLocation(",
        "ResourceLocation.withDefaultNamespace(" to "ResourceLocation(",
        "ItemStack.isSameItemSameComponents(" to "ItemStack.isSameItemSameTags(",
        "player?.level()?.tickRateManager()?.tickrate() ?: 20f" to "20f",
        "view.level().tickRateManager().tickrate()" to "20f",
        "v.level().tickRateManager().tickrate()" to "20f",
        "player.level().tickRateManager().tickrate()" to "20f",
        "view.level().tickRateManager()" to "LegacyTickRate",
        "serverPlayer.connection.latency()" to "serverPlayer.latency",
        "?.advancements?.get(id)" to "?.advancements?.getAdvancement(id)",
        "ResourceKey<LootTable>" to "ResourceLocation",
        "ResourceKey.create(Registries.LOOT_TABLE, TemperAndTang.id(\"blueprints/\$study\"))" to "TemperAndTang.id(\"blueprints/\$study\")",
        "Finish.REBOUND_HEAD -> Items.MACE" to "Finish.REBOUND_HEAD -> continue",
    )
    inputs.property("legacySymbols", symbols)
    filteringCharset = "UTF-8"
    filter { line: String ->
        if (line.startsWith("package ")) line + "\nimport com.bareminimumstudios.temperandtang.legacy.*"
        else if (line.trimStart().startsWith("Discovery(\"rebound_head\",")) null
        else symbols.entries.fold(line) { text, (current, legacy) -> text.replace(current, legacy) }
    }
}
kotlin {
    jvmToolchain(javaVersion)
    sourceSets.named("fabric$targetSuffix") {
        kotlin.srcDirs("src/fabric/$minecraftTarget/kotlin", legacySources, "src/$minecraftTarget/kotlin")

    }
    sourceSets.named("forge$targetSuffix") {
        kotlin.srcDirs("src/forge/$minecraftTarget/kotlin", legacySources, "src/$minecraftTarget/kotlin")

    }
    @OptIn(ExperimentalBuildToolsApi::class, ExperimentalKotlinGradlePluginApi::class)
    compilerVersion.set(libs.versions.kotlin.get())
    coreLibrariesVersion = libs.versions.kotlin.get()
}
tasks.withType<GenerateStubApi>().configureEach {
    outputDirectory.set(layout.buildDirectory.dir("generated/$name"))
}
dependencies {
    testImplementation(kotlin("test-junit5", "2.2.20"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.11.4")
}
tasks.withType<Test>().configureEach { useJUnitPlatform() }
tasks.withType<Jar>().matching { it.name == "fabric${targetSuffix}Jar" || it.name == "forge${targetSuffix}Jar" }.configureEach {
    from(rootProject.file("LICENSE")) { into("META-INF/licenses"); rename { "temperandtang-LICENSE" } }
    from(rootProject.file("THIRD_PARTY_NOTICES.txt")) { into("META-INF/licenses") }
}


configurations.matching { it.name.startsWith("kotlinCompilerPluginClasspath") }.configureEach {
    exclude(group = "net.msrandom", module = "kmp-actual-stubs-compiler-plugin")
}

// Convert only Minecraft's versioned formats. Keep the mod's own data layout.
fun org.gradle.api.tasks.AbstractCopyTask.legacyPaths() {
    eachFile {
        path = path.replace("/recipe/", "/recipes/").replace("/advancement/", "/advancements/")
            .replace("/loot_table/", "/loot_tables/").replace("/tags/item/", "/tags/items/")
            .replace("/tags/block/", "/tags/blocks/").replace("/neoforge/", "/forge/")
    }
    includeEmptyDirs = false
}
val legacyAssets = tasks.register<Sync>("legacyAssets") {
    from("src/main/resources", "src/1.20.1/resources")
    into(layout.buildDirectory.dir("generated/legacyAssets"))
    exclude("temperandtang.mixins.json", "**/*rebound_head*.json")
    legacyPaths()
    doLast {
        destinationDir.resolve("pack.mcmeta").writeText("""{"pack":{"pack_format":15,"description":"Temper & Tang"}}""")
        // Trial chambers don't exist in 1.20.1. Match the legacy loot destinations.
        val language = destinationDir.resolve("assets/temperandtang/lang/en_us.json")
        @Suppress("UNCHECKED_CAST")
        val labels = JsonSlurper().parseText(language.readText()) as MutableMap<String,Any>
        labels["blueprint.temperandtang.hardened_point.source"] = "Stronghold libraries and bastion treasure chests"
        language.writeText(JsonOutput.toJson(labels))
        // Import legacy ingots for heating. Export our own ingots as direct entries
        // so the aliases never refer back to the common tag and form a cycle.
        for (metal in listOf("iron", "gold", "copper", "netherite", "bronze", "tin", "steel", "silver")) {
            val common = destinationDir.resolve("data/c/tags/items/ingots/$metal.json")
            val values = (JsonSlurper().parseText(common.readText()) as Map<*, *>)["values"] as List<*>
            val aliases = listOf("forge:ingots/$metal", "c:${metal}_ingots")
            val references = aliases.map { mapOf("id" to "#$it", "required" to false) }
            common.writeText(JsonOutput.toJson(mapOf("values" to (values + references).distinct())))
            val own = values.filterIsInstance<String>().filter { it.startsWith("temperandtang:") }
            if (own.isEmpty()) continue
            for (alias in aliases) {
                val file = destinationDir.resolve("data/${alias.substringBefore(':')}/tags/items/${alias.substringAfter(':')}.json")
                file.parentFile.mkdirs()
                file.writeText(JsonOutput.toJson(mapOf("values" to own)))
            }
        }
        destinationDir.resolve("data").walkTopDown().filter { it.extension == "json" }.forEach { file ->
            val location = file.relativeTo(destinationDir).invariantSeparatorsPath
            if ("/loot_tables/blocks/" in location && file.name.endsWith("_ore.json")) {
                // 1.20 ignores component predicates, making an untranslated Silk Touch check always pass.
                val loot = JsonSlurper().parseText(file.readText())
                fun convertTool(value: Any?) {
                    when (value) {
                        is List<*> -> value.forEach(::convertTool)
                        is Map<*, *> -> if (value["condition"] == "minecraft:match_tool") {
                            @Suppress("UNCHECKED_CAST")
                            val tool = value["predicate"] as MutableMap<String, Any>
                            val predicates = tool.remove("predicates") as Map<*, *>
                            val enchants = predicates["minecraft:enchantments"] as List<*>
                            tool["enchantments"] = enchants.map {
                                val entry = it as Map<*, *>
                                mapOf("enchantment" to (entry["enchantments"] as String), "levels" to entry["levels"])
                            }
                        } else value.values.forEach(::convertTool)
                    }
                }
                convertTool(loot)
                file.writeText(JsonOutput.toJson(loot))
            } else if ("/loot_tables/" in location || "/forge/" in location) {
                file.writeText(file.readText().replace("neoforge:add_features", "forge:add_features")
                    .replace("minecraft:set_custom_data","minecraft:set_nbt")
                    .replace("{temperandtang_study:", "{'temperandtang:data':{temperandtang_study:")
                    .replace("\\\"}\"","\\\"}}\""))
            } else if ("/recipes/" in location || "/advancements/" in location) {
                @Suppress("UNCHECKED_CAST")
                val data = JsonSlurper().parseText(file.readText()) as MutableMap<String,Any>
                fun stack(value:Any?) {
                    @Suppress("UNCHECKED_CAST")
                    val map = value as? MutableMap<String,Any> ?: return
                    map.remove("id")?.let { map["item"] = it }
                }
                if ("/advancements/" in location) {
                    stack((data["display"] as? Map<*,*>)?.get("icon"))
                    val criteria = (data["criteria"] as? Map<*,*>)?.values.orEmpty()
                    for (criterion in criteria.filterIsInstance<Map<*,*>>()) {
                        val conditions = criterion["conditions"] as? Map<*,*> ?: continue
                        val items = conditions["items"] as? List<*> ?: continue
                        for (predicate in items.filterIsInstance<MutableMap<*,*>>()) {
                            val item = predicate["items"] as? String ?: continue
                            @Suppress("UNCHECKED_CAST")
                            val target = predicate as MutableMap<String,Any>
                            if (item.startsWith("#")) {
                                target.remove("items")
                                target["tag"] = item.drop(1)
                            } else target["items"] = listOf(item)
                        }
                    }
                } else {
                    stack(data["result"])
                    stack(data["failure_result"])
                    if (data["type"] in listOf("minecraft:blasting","minecraft:smelting"))
                        data["result"] = (data["result"] as Map<*,*>).get("item")!!
                }
                file.writeText(JsonOutput.toJson(data))
            }
        }
    }
}
sourceSets.main { resources.setSrcDirs(listOf(legacyAssets)) }
tasks.withType<ProcessResources>().matching { it.name != "processResources" }.configureEach { legacyPaths() }
