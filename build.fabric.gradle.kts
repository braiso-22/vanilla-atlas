// Shared by every mod made from the template (scripts/sync-template.sh): change it in the template.
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    // Applies the right Loom variant for the Minecraft version
    id("dev.kikugie.loom-back-compat")
    kotlin("jvm")
    id("me.modmuss50.mod-publish-plugin")
}

// DO NOT set group = ...!
version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = "${sc.properties["mod.id"]}-fabric"

val requiredJava = JavaVersion.VERSION_25

// Releases marked compatible on Modrinth
val compatibleVersions: List<String> = sc.properties.rawOrNull("mod", "mc_releases")
    ?.asList().orEmpty().map { it.toString() }

repositories {
    fun strictMaven(url: String, alias: String, vararg groups: String) = exclusiveContent {
        forRepository { maven(url) { name = alias } }
        filter { groups.forEach(::includeGroup) }
    }
    strictMaven("https://api.modrinth.com/maven", "Modrinth", "maven.modrinth")
}

dependencies {
    minecraft("com.mojang:minecraft:${sc.current.version}")
    loomx.applyMojangMappings()

    // Use `mod{dependency type}` even on 26.1+: loom-back-compat converts them
    modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")
    modImplementation("net.fabricmc:fabric-language-kotlin:${sc.properties["deps.fabric_language_kotlin"]}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${sc.properties["deps.fabric_api"]}")

    // Unit tests with Minecraft classes loaded (see src/test)
    testImplementation("net.fabricmc:fabric-loader-junit:${sc.properties["deps.fabric_loader"]}")
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// Generated resources (data generation), one folder per Minecraft drop, shared by both loaders.
// `./gradlew :<version>-fabric:runDatagen` writes it when fabric.mod.json has a `fabric-datagen`
// entrypoint; commit the result. Run it as a command of its own: in the same command as `build`
// Gradle refuses the overlap (the datagen needs the compiled mod, whose resources include its output).
val generatedResources = rootProject.file("src/generated/${sc.current.project.substringBefore('-')}")
val hasDatagen = rootProject.file("src/main/resources/fabric.mod.json").readText().contains("\"fabric-datagen\"")
sourceSets.main { resources.srcDir(generatedResources) }

loom {
    fabricModJsonPath = rootProject.file("src/main/resources/fabric.mod.json")
    accessWidenerPath = rootProject.file("src/main/resources/${sc.properties["mod.id"]}.ct")

    decompilerOptions.named("vineflower") {
        options.put("mark-corresponding-synthetics", "1") // Names lambdas: useful for mixins
    }

    runConfigs.all {
        preferGradleTask = true
        generateRunConfig = true
        runDirectory = rootProject.file("run") // Shared between versions and loaders
        jvmArguments.add("-Dmixin.debug.export=true")
    }
}

// End-to-end tests (src/gametest, not shipped):
// - game tests in a real dedicated server: `:26.3-fabric:runGameTest`, also run by `check`/`build`;
// - client game tests in a real client with keyboard and mouse: `:26.3-fabric:runClientGameTest`.
//   They open a game window, so `build` does not run them.
fabricApi {
    if (hasDatagen) configureDataGeneration {
        client = true
        outputDirectory = generatedResources
        addToResources = false // already a resource folder, above
    }

    configureTests {
        createSourceSet = true
        modId = "${sc.properties["mod.id"]}_gametest"
        enableGameTests = true
        enableClientGameTests = true
        eula = true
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
    test {
        useJUnitPlatform()
        // For DomainRuleTest: it reads the shared sources, not the ones Stonecutter generates
        val modPackage = sc.properties["mod.package"]
        inputs.property("mod_package", modPackage)
        systemProperty("mod.package", modPackage)
        systemProperty("mod.sources", rootProject.file("src/main").absolutePath)
    }

    // `build` also runs the game tests
    check {
        dependsOn("runGameTest")
    }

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
            register("loader", Regex("\\d+\\.\\d+").find(sc.properties["deps.fabric_loader"])!!.value)
            register("flk", sc.properties["deps.fabric_language_kotlin"].substringBefore('+'))
        }

        filesMatching("fabric.mod.json") { expand(props) }
        val mixinJava = "JAVA_${requiredJava.majorVersion}"
        filesMatching("*.mixins.json") { expand("java" to mixinJava) }

        exclude("META-INF/neoforge.mods.toml", ".cache/**")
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
        from(loomx.modJar.flatMap { it.archiveFile }, loomx.modSourcesJar.flatMap { it.archiveFile })
        into(rootProject.layout.buildDirectory.file("libs/${sc.properties["mod.version"]}"))
    }
}

// Publishes the jar to Modrinth: `./gradlew publishMods`, run by .github/workflows/build.yml when
// `mod.version` has no release yet. Without MODRINTH_TOKEN or a project ID it is a dry run.
publishMods {
    val modVersion = sc.properties["mod.version"]
    val modrinthId = sc.properties["publish.modrinth_id"]
    val token = providers.environmentVariable("MODRINTH_TOKEN")

    file = loomx.modJar.flatMap { it.archiveFile }
    version = project.version.toString()
    displayName = "${sc.properties["mod.name"]} $modVersion for Fabric ${sc.current.version}"
    type = when {
        "-alpha" in modVersion -> ALPHA
        "-beta" in modVersion -> BETA
        else -> STABLE
    }
    modLoaders.add("fabric")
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
        requires("fabric-api")
        requires("fabric-language-kotlin")
        additionalFile(loomx.modSourcesJar) {
            type = SOURCES_JAR
        }

        // The README up to «Development», with images and links pointing at GitHub. The same script
        // updates it between releases (.github/workflows/modrinth-description.yml).
        projectDescription = providers.exec {
            commandLine(rootProject.file("scripts/modrinth-description.sh").path)
        }.standardOutput.asText.map { it.trim() }
    }
}
