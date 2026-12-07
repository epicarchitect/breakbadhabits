package epicarchitect.breakbadhabits.detekt.rules

import dev.detekt.api.Config
import dev.detekt.test.lint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NoSelfVisibilityInComposableTest {
    private val rule = NoSelfVisibilityInComposable(Config.empty)

    @Test
    fun `reports early return in composable`() {
        assertEquals(
            1,
            rule.lint(
                """
                @Composable
                fun Screen(condition: Boolean) {
                    if (condition) return
                    println("content")
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports early return in composable block`() {
        assertEquals(
            1,
            rule.lint(
                """
                @Composable
                fun Screen(condition: Boolean) {
                    if (condition) {
                        return
                    }
                    println("content")
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports early return in composable with qualified annotation`() {
        assertEquals(
            1,
            rule.lint(
                """
                @androidx.compose.runtime.Composable
                fun Screen(condition: Boolean) {
                    if (condition) return
                    println("content")
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports composable with all content in if`() {
        assertEquals(
            1,
            rule.lint(
                """
                @Composable
                fun UpdateItem(canShow: Boolean) {
                    if (canShow) {
                        Item()
                    }
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports composable with all content in safe let`() {
        assertEquals(
            1,
            rule.lint(
                """
                @Composable
                fun Dialog(state: State?) {
                    state?.let { Item(it) }
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports composable with all content in forEach`() {
        assertEquals(
            1,
            rule.lint(
                """
                @Composable
                fun ItemList(items: List<Item>) {
                    items.forEach { Item(it) }
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports settings update item pattern`() {
        assertEquals(
            1,
            rule.lint(
                """
                @Composable
                fun SettingsUpdateItem() {
                    val appUpdateCanBeShown by appUpdateHandler.updateAvailable.collectAsState()

                    if (appUpdateCanBeShown) {
                        AdaptiveContent {
                            AppUpdateOfferCard()
                        }
                    }
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report composable with unconditional content`() {
        assertEquals(
            0,
            rule.lint(
                """
                @Composable
                fun Item(canShow: Boolean) {
                    Column {
                        Text("always")
                        if (canShow) Text("optional")
                    }
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report if with content in both branches`() {
        assertEquals(
            0,
            rule.lint(
                """
                @Composable
                fun Item(flag: Boolean) {
                    if (flag) Text("a") else Text("b")
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report when with content`() {
        assertEquals(
            0,
            rule.lint(
                """
                @Composable
                fun Item(value: Int) {
                    when (value) {
                        0 -> Text("zero")
                        else -> Text("other")
                    }
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report conditional side effect`() {
        assertEquals(
            0,
            rule.lint(
                """
                @Composable
                fun Analytics(enabled: Boolean) {
                    if (enabled) {
                        analytics.track("open")
                    }
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report effect only`() {
        assertEquals(
            0,
            rule.lint(
                """
                @Composable
                fun Effect(enabled: Boolean) {
                    LaunchedEffect(enabled) {
                        println("effect")
                    }
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report composable returning a value`() {
        assertEquals(
            0,
            rule.lint(
                """
                @Composable
                fun Value(condition: Boolean): Int {
                    if (condition) return 1
                    return 2
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report regular function`() {
        assertEquals(
            0,
            rule.lint(
                """
                fun regular(condition: Boolean) {
                    if (condition) return
                    println("content")
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report state readiness return`() {
        assertEquals(
            0,
            rule.lint(
                """
                @Composable
                fun Screen() {
                    val state = loadState() ?: return
                    println(state)
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report state readiness if`() {
        assertEquals(
            0,
            rule.lint(
                """
                @Composable
                fun Screen(id: Uuid) {
                    val state = rememberScreenState(id)
                    if (state != null) {
                        Text(state.title)
                    }
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports content guarded by parameter null check`() {
        assertEquals(
            1,
            rule.lint(
                """
                @Composable
                fun Content(riskMap: RiskMap?) {
                    if (riskMap != null) {
                        RiskMapCard(riskMap)
                    }
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report trailing return`() {
        assertEquals(
            0,
            rule.lint(
                """
                @Composable
                fun Screen() {
                    println("content")
                    return
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report labeled return from lambda`() {
        assertEquals(
            0,
            rule.lint(
                """
                @Composable
                fun Screen() {
                    listOf(1).forEach { value ->
                        if (value == 1) return@forEach
                    }
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report return from nested function`() {
        assertEquals(
            0,
            rule.lint(
                """
                @Composable
                fun Screen() {
                    fun nested() {
                        if (true) return
                    }
                    nested()
                }
                """.trimIndent(),
            ).size,
        )
    }
}
