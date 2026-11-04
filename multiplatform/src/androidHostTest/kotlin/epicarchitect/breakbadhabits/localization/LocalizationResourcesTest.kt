package epicarchitect.breakbadhabits.localization

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LocalizationResourcesTest {

    private val resourcesDir = listOf(
        File("src/commonMain/composeResources"),
        File("multiplatform/src/commonMain/composeResources")
    ).first { it.isDirectory }

    @Test
    fun englishAndRussianKeysMatch() {
        val english = resourcesDir.resolve("values")
        val russian = resourcesDir.resolve("values-ru")

        english.listFiles { file -> file.extension == "xml" }
            .orEmpty()
            .sortedBy { it.name }
            .forEach { file ->
                assertEquals(
                    resourceKeys(file),
                    resourceKeys(russian.resolve(file.name)),
                    "Key mismatch in ${file.name}"
                )
            }
    }

    @Test
    fun placeholdersMatch() {
        val english = resourcesDir.resolve("values")
        val russian = resourcesDir.resolve("values-ru")

        english.listFiles { file -> file.extension == "xml" }
            .orEmpty()
            .sortedBy { it.name }
            .forEach { file ->
                val en = flatResources(file)
                val ru = flatResources(russian.resolve(file.name))

                en.forEach { (key, value) ->
                    assertEquals(
                        placeholders(value),
                        placeholders(ru.getValue(key)),
                        "Placeholder mismatch in ${file.name}/$key"
                    )
                }
            }
    }

    @Test
    fun pluralCategoriesAreComplete() {
        val english = resourcesDir.resolve("values")
        val russian = resourcesDir.resolve("values-ru")

        english.listFiles { file -> file.extension == "xml" }
            .orEmpty()
            .sortedBy { it.name }
            .forEach { file ->
                val en = pluralCategories(file)
                val ru = pluralCategories(russian.resolve(file.name))

                en.forEach { (key, categories) ->
                    assertEquals(
                        setOf("one", "other"),
                        categories,
                        "English plural categories in ${file.name}/$key"
                    )
                    assertTrue(
                        setOf("one", "few", "many", "other") == ru.getValue(key),
                        "Russian plural categories in ${file.name}/$key"
                    )
                }
            }
    }

    private fun resourceKeys(file: File): Set<Pair<String, String>> =
        document(file).documentElement
            .childNodes
            .asSequence()
            .mapNotNull { it as? Element }
            .filter { it.tagName in setOf("string", "plurals", "string-array") }
            .map { it.tagName to it.getAttribute("name") }
            .toSet()

    private fun flatResources(file: File): Map<String, String> =
        document(file).documentElement
            .childNodes
            .asSequence()
            .mapNotNull { it as? Element }
            .filter { it.tagName in setOf("string", "plurals") }
            .associate { element ->
                val value = if (element.tagName == "string") {
                    element.textContent
                } else {
                    element.getElementsByTagName("item")
                        .asSequence()
                        .joinToString(" ") { it.textContent }
                }
                element.getAttribute("name") to value
            }

    private fun pluralCategories(file: File): Map<String, Set<String>> =
        document(file).documentElement
            .childNodes
            .asSequence()
            .mapNotNull { it as? Element }
            .filter { it.tagName == "plurals" }
            .associate { element ->
                val categories = element.getElementsByTagName("item")
                    .asSequence()
                    .mapNotNull { it as? Element }
                    .map { it.getAttribute("quantity") }
                    .toSet()
                element.getAttribute("name") to categories
            }

    private fun placeholders(value: String): Set<String> =
        Regex("%(?:\\d+\\$)?[a-zA-Z%]")
            .findAll(value)
            .map { it.value }
            .toSet()

    private fun document(file: File) =
        DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(file)

    private fun org.w3c.dom.NodeList.asSequence(): Sequence<org.w3c.dom.Node> =
        (0 until length).asSequence().map { item(it) }
}
