package epicarchitect.breakbadhabits.detekt.rules

import dev.detekt.api.Config
import dev.detekt.test.lint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NoContentDescriptionTest {
    private val rule = NoContentDescription(Config.empty)

    @Test
    fun `reports function parameter`() {
        assertEquals(
            1,
            rule.lint(
                """
                fun Icon(contentDescription: String?) = Unit
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports constructor parameter`() {
        assertEquals(
            1,
            rule.lint(
                """
                class Icon(val contentDescription: String?)
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports class property`() {
        assertEquals(
            1,
            rule.lint(
                """
                class Icon {
                    val contentDescription: String? = null
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports non null named argument`() {
        assertEquals(
            1,
            rule.lint(
                """
                fun screen() {
                    Icon(contentDescription = "Add")
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report null named argument`() {
        assertEquals(
            0,
            rule.lint(
                """
                fun screen() {
                    Icon(contentDescription = null)
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report local property`() {
        assertEquals(
            0,
            rule.lint(
                """
                fun screen() {
                    val contentDescription = null
                    println(contentDescription)
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report unrelated named argument`() {
        assertEquals(
            0,
            rule.lint(
                """
                fun screen() {
                    Text(text = "contentDescription")
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports non null positional icon description`() {
        assertEquals(
            1,
            rule.lint(
                """
                fun screen() {
                    Icon(Icons.Default.Add, "Add")
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports non null positional image description`() {
        assertEquals(
            1,
            rule.lint(
                """
                fun screen() {
                    Image(painter, "Logo")
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report null positional icon description`() {
        assertEquals(
            0,
            rule.lint(
                """
                fun screen() {
                    Icon(Icons.Default.Add, null)
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report second positional argument of unrelated call`() {
        assertEquals(
            0,
            rule.lint(
                """
                fun screen() {
                    Text("id", "contentDescription")
                }
                """.trimIndent(),
            ).size,
        )
    }
}
