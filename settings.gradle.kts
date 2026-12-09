pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/") { name = "FabricMC" }
        maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
        maven("https://maven.kikugie.dev/snapshots") { name = "KikuGie Snapshots" }
    }
    plugins {
        // Must not be newer than the Kotlin that Kotlin for Forge ships (see stonecutter.properties.toml)
        kotlin("jvm") version "2.4.21"
        id("net.neoforged.moddev") version "2.0.150"
        // Publishes to Modrinth (`publishMods`, see .github/workflows/build.yml)
        id("me.modmuss50.mod-publish-plugin") version "2.2.1"
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10.1"
    // Applies the right Loom variant for each Minecraft version (26.1+ is not obfuscated)
    id("dev.kikugie.loom-back-compat") version "0.4.3"
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
    create(rootProject) {
        /**
         * Creates `versions/{project}-{loader}` subprojects, each built by `build.{loader}.gradle.kts`.
         */
        fun match(project: String, vararg loaders: String, version: String = project) {
            for (loader in loaders) version("$project-$loader", version).buildscript("build.$loader.gradle.kts")
        }

        match("26.3", "fabric", "neoforge")
        // NeoForge 26.4 waits for Kotlin for Forge: 6.5.0 refuses to load on 26.4.
        // Add "neoforge" back once a release supports it (its properties are already set).
        match("26.4", "fabric")
        vcsVersion = "26.3-fabric"
    }
}

rootProject.name = "Vanilla Atlas"
