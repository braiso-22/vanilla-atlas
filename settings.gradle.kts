// Shared by every mod made from the template (scripts/sync-template.sh): mod-specific values live
// in stonecutter.properties.toml.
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

val modProperties = file("stonecutter.properties.toml").readText()
fun property(key: String): String = Regex("""(?m)^${Regex.escape(key)} *= *"(.*)"""").find(modProperties)
    ?.groupValues?.get(1) ?: error("stonecutter.properties.toml has no $key")

stonecutter {
    create(rootProject) {
        // One `versions/{minecraft}-{loader}` subproject per `[fabric."<minecraft>"]` or
        // `[neoforge."<minecraft>"]` table, built by `build.{loader}.gradle.kts`. A table can set
        // `mod.mc_build` to build against another release than its name (e.g. a later patch).
        val tables = Regex("""(?m)^\[(fabric|neoforge)\."([^"]+)"]((?:\n(?!\[).*)*)""").findAll(modProperties)
        for (table in tables) {
            val (loader, minecraft, body) = table.destructured
            val build = Regex("""(?m)^mod\.mc_build *= *"(.*)"""").find(body)?.groupValues?.get(1) ?: minecraft
            version("$minecraft-$loader", build).buildscript("build.$loader.gradle.kts")
        }
        vcsVersion = property("mod.vcs_version")
    }
}

rootProject.name = property("mod.name")
