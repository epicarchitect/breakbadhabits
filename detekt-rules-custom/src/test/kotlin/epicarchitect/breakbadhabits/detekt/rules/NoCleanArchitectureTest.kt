package epicarchitect.breakbadhabits.detekt.rules

import dev.detekt.api.Config
import dev.detekt.test.lint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NoCleanArchitectureTest {
    private val rule = NoCleanArchitecture(Config.empty)

    @Test
    fun `reports repository class`() {
        assertEquals(
            1,
            rule.lint(
                """
                class HabitRepository
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports use case interface`() {
        assertEquals(
            1,
            rule.lint(
                """
                interface LoadHabitsUseCase
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports interactor object`() {
        assertEquals(
            1,
            rule.lint(
                """
                object HabitInteractor
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports mapper type alias`() {
        assertEquals(
            1,
            rule.lint(
                """
                typealias HabitMapper = (String) -> String
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports data source class`() {
        assertEquals(
            1,
            rule.lint(
                """
                class HabitsDataSource
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports domain segment`() {
        assertEquals(
            1,
            rule.lint(
                """
                package epicarchitect.breakbadhabits.domain
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports repository segment`() {
        assertEquals(
            1,
            rule.lint(
                """
                package epicarchitect.breakbadhabits.data.repository
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports use case segment`() {
        assertEquals(
            1,
            rule.lint(
                """
                package epicarchitect.breakbadhabits.usecases
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports suffix and package in one file`() {
        assertEquals(
            2,
            rule.lint(
                """
                package epicarchitect.breakbadhabits.domain

                class HabitRepository
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report converter`() {
        assertEquals(
            0,
            rule.lint(
                """
                class HabitOrderConverter
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report result model`() {
        assertEquals(
            0,
            rule.lint(
                """
                class BackupResult
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report database package`() {
        assertEquals(
            0,
            rule.lint(
                """
                package epicarchitect.breakbadhabits.database
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report feature package`() {
        assertEquals(
            0,
            rule.lint(
                """
                package epicarchitect.breakbadhabits.screens.habits.details
                """.trimIndent(),
            ).size,
        )
    }
}
