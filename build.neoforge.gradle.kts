// Shared by every mod made from the template (scripts/sync-template.sh): change it in the template.
import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("net.neoforged.moddev")
    kotlin("jvm")
    id("me.modmuss50.mod-publish-plugin")
}

version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = "${sc.properties["mod.id"]}-neoforge"

val requiredJava = JavaVersion.VERSION_25

// Releases marked compatible on Modrinth
val compatibleVersions: List<String> = sc.properties.rawOrNull("mod", "mc_releases")
    ?.asList().orEmpty().map { it.toString() }

repositories {
    fun strictMaven(url: String, alias: String, vararg groups: String) = exclusiveContent {
        forRepository { maven(url) { name = alias } }
        filter { groups.forEach(::includeGroup) }
    }
    strictMaven("https://thedarkcolour.github.io/KotlinForForge/", "Kotlin for Forge", "thedarkcolour")
    strictMaven("https://api.modrinth.com/maven", "Modrinth", "maven.modrinth")
}

dependencies {
    implementation("thedarkcolour:kotlinforforge-neoforge:${sc.properties["deps.kotlin_for_forge"]}")
}

// Generated resources of this Minecraft drop, written by Fabric's datagen (see build.fabric.gradle.kts)
sourceSets.main { resources.srcDir(rootProject.file("src/generated/${sc.current.project.substringBefore('-')}")) }

neoForge {
    version = sc.properties["deps.neo_loader"]

    mods {
        register(sc.properties["mod.id"]) {
            sourceSet(sourceSets.main.get())
        }
    }

    runs {
        register("client") {
            gameDirectory = rootProject.file("run")
            client()
        }
        register("server") {
            gameDirectory = rootProject.file("run")
            server()
        }
    }
}

java {
    withSourcesJar()
    targetCompatibility = requiredJava
    sourceCompatibility = requiredJava
    toolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        languageVersion = JavaLanguageVersion.of(requiredJava.majorVersion)
    }
}

kotlin {
    compilerOptions.jvmTarget = JvmTarget.fromTarget(requiredJava.majorVersion)
}

tasks {
    processResources {
        fun MutableMap<String, String>.register(key: String, value: String) {
            inputs.property(key, value)
            set(key, value)
        }

        val props = buildMap {
            register("id", sc.properties["mod.id"])
            register("name", sc.properties["mod.name"])
            register("version", sc.properties["mod.version"])
            register("minecraft", sc.properties["mod.mc_compat"])
            register("kff", sc.properties["deps.kotlin_for_forge"].substringBeforeLast('.'))
        }

        filesMatching("META-INF/neoforge.mods.toml") { expand(props) }
        val mixinJava = "JAVA_${requiredJava.majorVersion}"
        filesMatching("*.mixins.json") { expand("java" to mixinJava) }

        exclude("fabric.mod.json", "*.ct", ".cache/**")
    }

    // Lets the dev server read console commands, as Loom does on Fabric
    named<JavaExec>("runServer") {
        standardInput = System.`in`
    }

    // The unit tests only run on Fabric (fabric-loader-junit): here src/test compiles to nothing
    test {
        failOnNoDiscoveredTests = false
    }

    named("createMinecraftArtifacts") {
        dependsOn("stonecutterGenerate")
        usesService(StonecutterTaskMutexService.create(gradle, name))
    }

    // Ships the license inside the mod jar
    withType<Jar> {
        val name = sc.properties["mod.id"]
        inputs.property("mod_id", name)
        from(rootProject.file("LICENSE")) { rename { "$it-$name" } }
    }

    register<Copy>("buildAndCollect") {
        group = "build"
        description = "Builds mod jars and copies them to `build/libs/{mod version}/`"

        inputs.property("version", sc.properties["mod.version"])
        from(jar.flatMap { it.archiveFile }, named<Jar>("sourcesJar").flatMap { it.archiveFile })
        into(rootProject.layout.buildDirectory.file("libs/${sc.properties["mod.version"]}"))
    }
}

// Publishes the jar to Modrinth, like on Fabric (see build.fabric.gradle.kts, which also sets the
// project description). Without MODRINTH_TOKEN or a project ID it is a dry run.
publishMods {
    val modVersion = sc.properties["mod.version"]
    val modrinthId = sc.properties["publish.modrinth_id"]
    val token = providers.environmentVariable("MODRINTH_TOKEN")

    file = tasks.jar.flatMap { it.archiveFile }
    version = project.version.toString()
    displayName = "${sc.properties["mod.name"]} $modVersion for NeoForge ${sc.current.version}"
    type = when {
        "-alpha" in modVersion -> ALPHA
        "-beta" in modVersion -> BETA
        else -> STABLE
    }
    modLoaders.add("neoforge")
    dryRun = token.map { it.isBlank() || modrinthId.isBlank() }.orElse(true)

    // The `## <version>` section of CHANGELOG.md
    changelog = providers.fileContents(rootProject.layout.projectDirectory.file("CHANGELOG.md")).asText.map { text ->
        val section = text.lines()
            .dropWhile { it.trim() != "## $modVersion" }.drop(1)
            .takeWhile { !it.startsWith("## ") }
            .joinToString("\n").trim()
        section.ifEmpty { error("CHANGELOG.md has no `## $modVersion` section") }
    }

    modrinth {
        accessToken = token
        projectId = modrinthId
        minecraftVersions.addAll(compatibleVersions)
        environment = CLIENT_AND_SERVER
        requires("kotlin-for-forge")
        additionalFile(tasks.named<Jar>("sourcesJar")) {
            type = SOURCES_JAR
        }
    }
}
