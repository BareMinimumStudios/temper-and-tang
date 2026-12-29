import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import net.msrandom.stubs.GenerateStubApi
import org.jetbrains.kotlin.buildtools.api.ExperimentalBuildToolsApi
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
plugins {
    `maven-publish`
    kotlin("jvm") version libs.versions.kotlin
    alias(libs.plugins.cloche)
    id("dev.mixinmcp.decompile") version "1.7.1"
}
val minecraftTarget = providers.gradleProperty("minecraftTarget").getOrElse("1.21.1")
require(minecraftTarget in setOf("1.21.1", "26.3")) { "Unsupported Minecraft target: $minecraftTarget" }
val modern = minecraftTarget == "26.3"
val targetSuffix = minecraftTarget.replace(".", "")
val javaVersion = if (modern) 25 else 21
val fabricLoaderVersion = if (modern) "0.19.5" else libs.versions.fabric.loader.get()
val fabricApiVersion = if (modern) "0.167.0+26.3" else libs.versions.fabric.api.get()
val fabricKotlinVersion = if (modern) "1.14.2+kotlin.2.4.21" else libs.versions.fabric.language.kotlin.get()
val neoforgeVersion = if (modern) "26.3.0.115" else libs.versions.neoforge.loader.get()
val kotlinForForgeVersion = if (modern) "6.5.0" else libs.versions.neoforge.language.kotlin.get()
val fzzyFabricVersion = if (modern) "0.7.7+fix3+26.3" else libs.versions.fzzy.fabric.get()
val fzzyNeoforgeVersion = if (modern) "0.7.7+fix3+26.3+neoforge" else libs.versions.fzzy.neoforge.get()

group = providers.gradleProperty("maven_group").get()
version = providers.gradleProperty("mod_version").get()
repositories {
    cloche.librariesMinecraft()
    mavenCentral()
    maven("https://maven.ladysnake.org/releases") { content { includeGroup("org.ladysnake.cardinal-components-api") } }
    cloche { main(); mavenFabric(); mavenNeoforgedMeta(); mavenNeoforged(); mavenParchment() }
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
            dependency { modId = "minecraft"; version { start = minecraftTarget; end = if (modern) "26.3.1" else "1.21.2"; endExclusive = true } }
        }
    }
    common {
        if (!modern) mappings { official(); parchment(libs.versions.parchment) }
        mixins.from(if (modern) "src/26.3/resources/temperandtang.mixins.json" else "src/main/resources/temperandtang.mixins.json")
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
            if (modern) {
                modImplementation("maven.modrinth:fzzy-config:YkOumqzV")
                modImplementation("maven.modrinth:diegesis-api:HsxwNbOW")
                modImplementation("maven.modrinth:trinkets-updated:lVR1OKgV")
                modImplementation("maven.modrinth:ranged-weapon-api:5ywtfrkS")
                modCompileOnly("maven.modrinth:jade:71CTWqdE")
                modCompileOnly("maven.modrinth:jei:s5IfQyC6")
            } else {
                modImplementation(libs.fzzy.config.fabric)
                modImplementation(libs.diegesis.fabric)
                modImplementation("maven.modrinth:trinkets:JagCscwi")
                modImplementation("maven.modrinth:ranged-weapon-api:D23XVjUe")
                // Trinkets bundles this API at runtime.
                modCompileOnly("org.ladysnake.cardinal-components-api:cardinal-components-base:6.1.0")
                modCompileOnly(libs.emi.fabric)
                modCompileOnly("maven.modrinth:jade:UyQM9mfd")
                modCompileOnly(libs.jei.fabric)
            }
            compileOnly(libs.mixinextras)
        }
        metadata {
            dependencies {
                dependency { modId = "java"; version(javaVersion.toString()) }
                dependency { modId = "fabric-api"; version(fabricApiVersion) }
                dependency { modId = "fabric-language-kotlin"; version(fabricKotlinVersion) }
                dependency { modId = "fzzy_config"; version(fzzyFabricVersion) }
                dependency { modId = "ranged_weapon_api"; version(if (modern) "4.0.0" else "3.0.0") }
                dependency { modId = "diegesis"; version("1.0.0-beta.19") }
                dependency {
                    modId = if (modern) "trinkets_updated" else "trinkets"
                    version(if (modern) "4.2.0" else "3.10.0")
                }
            }
            if (!modern) entrypoint("emi") { value.set("com.bareminimumstudios.temperandtang.compat.viewer.TemperEmiPlugin") }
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
    neoforge("neoforge:$minecraftTarget") {
        sourceSet.resources.srcDir("src/neoforge/resources")
        minecraftVersion = minecraftTarget
        loaderVersion = neoforgeVersion
        runs { server(); client() }
        dependencies {
            modImplementation("thedarkcolour:kotlinforforge-neoforge:$kotlinForForgeVersion")
            if (modern) {
                modImplementation("maven.modrinth:fzzy-config:FS7j9uST")
                modImplementation("maven.modrinth:diegesis-api:tbUr385F")
                modImplementation("maven.modrinth:curios:bSnCUKKF")
                modImplementation("maven.modrinth:ranged-weapon-api:WPQVFuAQ")
                modCompileOnly("maven.modrinth:jade:dVB8U7Td")
                modCompileOnly("maven.modrinth:jei:Hod891eG")
            } else {
                modImplementation(libs.fzzy.config.neoforge)
                modImplementation(libs.diegesis.neoforge)
                modImplementation("maven.modrinth:curios:8lywiRts")
                modImplementation("maven.modrinth:ranged-weapon-api:WxNYN3Zh")
                modCompileOnly(libs.emi.neoforge)
                modCompileOnly("maven.modrinth:jade:j3kLnyzH")
                modCompileOnly(libs.jei.neoforge)
            }
            compileOnly(libs.mixinextras)
        }
        metadata {
            modLoader = "kotlinforforge"
            loaderVersion { start = kotlinForForgeVersion }
            blurLogo = false
            dependencies {
                dependency { modId = "neoforge"; version(neoforgeVersion) }
                dependency { modId = "kotlinforforge"; version(kotlinForForgeVersion) }
                dependency { modId = "fzzy_config"; version(fzzyNeoforgeVersion) }
                dependency { modId = "ranged_weapon_api"; version(if (modern) "4.0.0" else "3.0.0") }
                dependency { modId = "diegesis"; version("1.0.0-beta.19") }
                dependency { modId = "curios"; version(if (modern) "17.0.2" else "9.6.1") }
            }
        }
    }
}
configurations.matching { it.name == "apiElements" || it.name == "runtimeElements" }.configureEach {
    outgoing.capability("$group:${project.name}-server:$version")
}
tasks.matching { !modern && it.name.startsWith("accessWidenFabric1211") }.configureEach {
    dependsOn("generateFabric1211MappingsArtifact")
}
kotlin {
    jvmToolchain(javaVersion)
    sourceSets.named("fabric$targetSuffix") {
        kotlin.srcDirs("src/fabric/$minecraftTarget/kotlin", "src/loaderShared/kotlin", "src/$minecraftTarget/kotlin")
        if (modern) kotlin.exclude("**/TemperEmiPlugin.kt")
    }
    sourceSets.named("neoforge$targetSuffix") {
        kotlin.srcDirs("src/neoforge/$minecraftTarget/kotlin", "src/loaderShared/kotlin", "src/$minecraftTarget/kotlin")
        if (modern) kotlin.exclude("**/TemperEmiPlugin.kt")
    }
    @OptIn(ExperimentalBuildToolsApi::class, ExperimentalKotlinGradlePluginApi::class)
    compilerVersion.set(if (modern) libs.versions.kotlin.get() else "2.2.20")
    coreLibrariesVersion = if (modern) libs.versions.kotlin.get() else "2.2.20"
}
tasks.withType<GenerateStubApi>().configureEach {
    outputDirectory.set(layout.buildDirectory.dir("generated/$name"))
}
dependencies {
    testImplementation(kotlin("test-junit5", "2.2.20"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.11.4")
}
tasks.withType<Test>().configureEach { useJUnitPlatform() }
tasks.withType<Jar>().matching { it.name == "fabric${targetSuffix}Jar" || it.name == "neoforge${targetSuffix}Jar" }.configureEach {
    from(rootProject.file("LICENSE")) { into("META-INF/licenses"); rename { "temperandtang-LICENSE" } }
    from(rootProject.file("THIRD_PARTY_NOTICES.txt")) { into("META-INF/licenses") }
}

// Build 26.3 item and equipment definitions from the shared models and textures.
if (modern) {
    val sharedResources = layout.projectDirectory.dir("src/main/resources")
    val assets = sharedResources.dir("assets/temperandtang")
    val legacyFeatures = layout.projectDirectory.dir("src/main/resources/data/temperandtang/worldgen/configured_feature")
    val generated = layout.buildDirectory.dir("generated/modernEquipment")
    val generateEquipmentAssets = tasks.register("generateEquipmentAssets") {
        inputs.dir(sharedResources)
        outputs.dir(generated)
        doLast {
            project.sync {
                from(sharedResources)
                into(generated)
            }
            // 26.3 resolves advancement backgrounds as GUI sprites.
            val rootAdvancement = generated.get().file("data/temperandtang/advancement/workshop/root.json").asFile
            rootAdvancement.writeText(rootAdvancement.readText().replace(
                "minecraft:textures/gui/advancements/backgrounds/stone.png", "minecraft:gui/advancements/backgrounds/stone"
            ))
            val featureOutput = generated.get().dir("data/temperandtang/worldgen/feature").asFile
            featureOutput.mkdirs()
            legacyFeatures.asFile.listFiles().orEmpty().filter { it.extension == "json" }.forEach { feature ->
                val legacy = JsonSlurper().parse(feature) as Map<*, *>
                val configuration = legacy["config"] as Map<*, *>
                val targets = (configuration["targets"] as List<*>).map { entry ->
                    val target = entry as Map<*, *>
                    mapOf("target" to target["target"], "state" to (target["state"] as Map<*, *>)["Name"])
                }
                val converted = configuration.toMutableMap().apply {
                    put("type", legacy["type"])
                    put("targets", targets)
                }
                featureOutput.resolve(feature.name).writeText(JsonOutput.toJson(converted) + "\n")
            }
            fun modernLoot(value: Any?): Any? = when (value) {
                is List<*> -> value.map(::modernLoot)
                is Map<*, *> -> {
                    val converted = linkedMapOf<Any?, Any?>()
                    for ((key, entry) in value) {
                        when (key) {
                            "conditions" -> {
                                val terms = (entry as List<*>).map(::modernLoot)
                                converted["condition"] = if (terms.size == 1) terms.first()
                                    else mapOf("type" to "minecraft:all_of", "terms" to terms)
                            }
                            "functions" -> converted["modifier"] = modernLoot(entry)
                            "condition", "function" -> converted["type"] = entry
                            else -> converted[key] = modernLoot(entry)
                        }
                    }
                    if (converted["type"] == "minecraft:block_state_property") {
                        converted["type"] = "minecraft:match_block"
                        converted["blocks"] = converted.remove("block")
                        converted["state"] = converted.remove("properties")
                    }
                    if (converted["type"] == "minecraft:match_tool") "minecraft:tool/can_silk_touch" else converted
                }
                else -> value
            }
            val loot = generated.get().dir("data/temperandtang/loot_table").asFile
            loot.walkTopDown().filter { it.extension == "json" }.forEach { table ->
                table.writeText(JsonOutput.toJson(modernLoot(JsonSlurper().parse(table))) + "\n")
            }
            val root = generated.get().dir("assets/temperandtang").asFile
            // Station models sample the block atlas. Keep the inventory art as the single source.
            val dish = root.resolve("models/diegesis/temper_dish.json")
            root.resolve("textures/item/tempering_compound.png").copyTo(
                root.resolve("textures/block/temper_dish.png"), overwrite = true)
            dish.writeText(dish.readText().replace("temperandtang:item/tempering_compound",
                "temperandtang:block/temper_dish"))

            val items = root.resolve("items").apply { mkdirs() }
            val equipment = root.resolve("equipment").apply { mkdirs() }
            assets.dir("models/item").asFile.listFiles().orEmpty().filter { it.extension == "json" }.forEach { model ->
                val id = model.nameWithoutExtension
                items.resolve(model.name).writeText(
                    """{"model":{"type":"minecraft:model","model":"temperandtang:item/$id"}}""" + "\n"
                )
            }
            for (metal in listOf("tin", "bronze", "silver", "steel")) {
                equipment.resolve("$metal.json").writeText(
                    """{"layers":{"humanoid":[{"texture":"temperandtang:$metal"}],"humanoid_leggings":[{"texture":"temperandtang:$metal"}]}}""" + "\n"
                )
                for ((layer, source) in listOf("humanoid" to 1, "humanoid_leggings" to 2)) {
                    val texture = root.resolve("textures/entity/equipment/$layer/$metal.png")
                    texture.parentFile.mkdirs()
                    assets.file("textures/models/armor/${metal}_layer_$source.png").asFile.copyTo(texture, overwrite = true)
                }
            }
        }
    }
    sourceSets.main { resources.setSrcDirs(listOf(generateEquipmentAssets)) }
}


// The shared Kotlin rules are game-independent. Cloche's stub compiler plugin
// targets Kotlin 2.2, while Java 25 class output needs the updated compiler.
if (modern) {
    configurations.matching { it.name.startsWith("kotlinCompilerPluginClasspath") }.configureEach {
        exclude(group = "net.msrandom", module = "kmp-actual-stubs-compiler-plugin")
    }
}
