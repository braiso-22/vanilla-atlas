package vanillaatlas.domain

//? if fabric {
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Shared rule of every mod made from the template: the `<package>.domain` package does not know
 * about Minecraft, the loaders or Stonecutter, so it is the same code for every version and loader.
 * Version- and loader-specific code goes in the adapters around it.
 *
 * Reads the shared sources (`src/main`, passed by build.fabric.gradle.kts), not the copy Stonecutter
 * generates for each version, so that `//?` comments are still there.
 */
class DomainRuleTest {
    private val forbiddenImports = listOf(
        "net.minecraft.", "com.mojang.", "net.fabricmc.", "net.neoforged.", "thedarkcolour.",
        "org.spongepowered.",
    )
    // `//?`, `//$` and their block forms. Built without a literal slash-star: on NeoForge Stonecutter
    // wraps this file in a block comment, and Kotlin block comments nest.
    private val stonecutterComments = listOf("?", "$").flatMap { listOf("//$it", "/" + "*$it") }

    private fun domainSources(): List<File> {
        val sources = File(System.getProperty("mod.sources") ?: error("run through Gradle: mod.sources is not set"))
        val modPackage = System.getProperty("mod.package") ?: error("run through Gradle: mod.package is not set")
        val domain = listOf("kotlin", "java").map { File(sources, "$it/${modPackage.replace('.', '/')}/domain") }
        return domain.flatMap { dir -> dir.walk().filter { it.isFile && it.extension in setOf("kt", "java") }.toList() }
    }

    @Test
    fun domainIsPlainKotlin() {
        val problems = domainSources().flatMap { file ->
            file.readLines().mapIndexedNotNull { index, line ->
                val text = line.trim()
                val where = "${file.name}:${index + 1}"
                when {
                    text.startsWith("import ") && forbiddenImports.any { text.removePrefix("import ").startsWith(it) } ->
                        "$where imports Minecraft or a loader: $text"
                    stonecutterComments.any { it in text } -> "$where has a Stonecutter comment: $text"
                    else -> null
                }
            }
        }
        assertTrue(problems.isEmpty(), "The domain must not depend on Minecraft, loaders or versions:\n" + problems.joinToString("\n"))
    }

    @Test
    fun theRuleSeesTheDomain() {
        // Fails if the package or the path is wrong, so the other test cannot pass by finding nothing
        assertTrue(domainSources().isNotEmpty(), "No sources found in the domain package")
    }
}
//?}
