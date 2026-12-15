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

    @Test
    fun `reports banner visibility decided inside section`() {
        assertEquals(
            1,
            rule.lint(
                """
                @Composable
                fun InstallSection() {
                    val bannerVisible = rememberBannerVisible()

                    TrackPin()

                    when (bannerVisible) {
                        true -> InstallBanner()
                        null, false -> Unit
                    }

                    Feedback()
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report dialog before unconditional content`() {
        assertEquals(
            0,
            rule.lint(
                """
                @Composable
                fun Screen(showDialog: Boolean) {
                    if (showDialog) {
                        AlertDialog()
                    }
                    Column {
                        Text("content")
                    }
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report dialog after unconditional content`() {
        assertEquals(
            0,
            rule.lint(
                """
                @Composable
                fun Screen(showDialog: Boolean) {
                    Column {
                        Text("content")
                    }
                    if (showDialog) {
                        AlertDialog()
                    }
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report optional sections before unconditional sections`() {
        assertEquals(
            0,
            rule.lint(
                """
                @Composable
                fun Sections(showPremium: Boolean, showWidget: Boolean) {
                    if (showPremium) {
                        PremiumItem()
                    }
                    if (showWidget) {
                        WidgetSection()
                    }
                    DataSection()
                    AboutSection()
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report conditional content inside nested layout containers`() {
        assertEquals(
            0,
            rule.lint(
                """
                @Composable
                fun Banner(visible: Boolean) {
                    Box {
                        Column {
                            if (visible) {
                                Text("banner")
                            }
                        }
                    }
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report conditional decoration inside layout container`() {
        assertEquals(
            0,
            rule.lint(
                """
                @Composable
                fun Banner(showBadge: Boolean) {
                    Card {
                        if (showBadge) {
                            Text("badge")
                        }
                    }
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report optional content beside unconditional content in container`() {
        assertEquals(
            0,
            rule.lint(
                """
                @Composable
                fun Screen(showExtra: Boolean) {
                    Column {
                        Header()
                        if (showExtra) {
                            Extra()
                        }
                    }
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports conditional content beside local effect composable`() {
        assertEquals(
            1,
            rule.lint(
                """
                @Composable
                fun ObserveSomething() {
                    LaunchedEffect(Unit) {
                        println("observe")
                    }
                }

                @Composable
                fun Screen(visible: Boolean) {
                    ObserveSomething()
                    if (visible) {
                        Banner()
                    }
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports when without subject and else`() {
        assertEquals(
            1,
            rule.lint(
                """
                @Composable
                fun Screen(first: Boolean, second: Boolean) {
                    when {
                        first -> FirstDialog()
                        second -> SecondDialog()
                    }
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports nested conditional content`() {
        assertEquals(
            1,
            rule.lint(
                """
                @Composable
                fun Screen(first: Boolean, second: Boolean) {
                    if (first) {
                        if (second) {
                            Banner()
                        }
                    }
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `reports only conditional local helper`() {
        assertEquals(
            1,
            rule.lint(
                """
                @Composable
                fun MaybeBanner(visible: Boolean) {
                    if (visible) {
                        Banner()
                    }
                }

                @Composable
                fun Screen(visible: Boolean) {
                    MaybeBanner(visible)
                }
                """.trimIndent(),
            ).size,
        )
    }

    @Test
    fun `does not report local ui helper`() {
        assertEquals(
            0,
            rule.lint(
                """
                @Composable
                fun ActionButton(onClick: () -> Unit) {
                    TextButton(onClick = onClick) {
                        Text("ok")
                    }
                }

                @Composable
                fun Screen() {
                    ActionButton(onClick = {})
                }
                """.trimIndent(),
            ).size,
        )
    }
}
