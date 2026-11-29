import net.msrandom.stubs.GenerateStubApi
import org.jetbrains.kotlin.buildtools.api.ExperimentalBuildToolsApi
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
plugins {
    `maven-publish`
    kotlin("jvm") version libs.versions.kotlin
    alias(libs.plugins.cloche)
}
val minecraftTarget = providers.gradleProperty("minecraftTarget").getOrElse("1.21.1")
require(minecraftTarget in setOf("1.21.1", "26.3")) { "Unsupported Minecraft target: $minecraftTarget" }
val modern = minecraftTarget == "26.3"
val targetSuffix = minecraftTarget.replace(".", "")
val javaVersion = if (modern) 25 else 21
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
        mixins.from("src/main/resources/temperandtang.mixins.json")
        sourceSet.resources.exclude("temperandtang.mixins.json")
    }
    fabric("fabric:$minecraftTarget") {
        minecraftVersion = minecraftTarget
        loaderVersion = libs.versions.fabric.loader
        includedClient()
        runs { server(); client() }
        dependencies {
            fabricApi(fabricApiVersion.substringBefore('+'))
            modImplementation("net.fabricmc:fabric-language-kotlin:$fabricKotlinVersion")
            if (modern) {
                modImplementation("maven.modrinth:fzzy-config:YkOumqzV")
                modImplementation("maven.modrinth:diegesis-api:HsxwNbOW")
                modCompileOnly("maven.modrinth:jei:s5IfQyC6")
            } else {
                modImplementation(libs.fzzy.config.fabric)
                modImplementation(libs.diegesis.fabric)
                modCompileOnly(libs.emi.fabric)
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
                dependency { modId = "diegesis"; version("1.0.0-beta.19") }
            }
            if (!modern) entrypoint("emi") { value.set("com.bareminimumstudios.temperandtang.compat.viewer.TemperEmiPlugin") }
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
        minecraftVersion = minecraftTarget
        loaderVersion = neoforgeVersion
        runs { server(); client() }
        dependencies {
            modImplementation("thedarkcolour:kotlinforforge-neoforge:$kotlinForForgeVersion")
            if (modern) {
                modImplementation("maven.modrinth:fzzy-config:FS7j9uST")
                modImplementation("maven.modrinth:diegesis-api:tbUr385F")
                modCompileOnly("maven.modrinth:jei:Hod891eG")
            } else {
                modImplementation(libs.fzzy.config.neoforge)
                modImplementation(libs.diegesis.neoforge)
                modCompileOnly(libs.emi.neoforge)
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
                dependency { modId = "diegesis"; version("1.0.0-beta.19") }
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
    val assets = layout.projectDirectory.dir("src/main/resources/assets/temperandtang")
    val generated = layout.buildDirectory.dir("generated/modernEquipment")
    val generateEquipmentAssets by tasks.registering {
        inputs.dir(assets.dir("models/item"))
        inputs.dir(assets.dir("textures/models/armor"))
        outputs.dir(generated)
        doLast {
            val root = generated.get().dir("assets/temperandtang").asFile
            val items = root.resolve("items").apply { mkdirs() }
            val equipment = root.resolve("equipment").apply { mkdirs() }
            assets.dir("models/item").asFile.listFiles().orEmpty().filter { it.extension == "json" }.forEach { model ->
                val id = model.nameWithoutExtension
                items.resolve(model.name).writeText(
                    """{"model":{"type":"minecraft:model","model":"temperandtang:item/$id"}}""" + "\n"
                )
            }
            for (metal in listOf("tin", "bronze", "steel")) {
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
    sourceSets.main { resources.srcDir(generateEquipmentAssets) }
}
