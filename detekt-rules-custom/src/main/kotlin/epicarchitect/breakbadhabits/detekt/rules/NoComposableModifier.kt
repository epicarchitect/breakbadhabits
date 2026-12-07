package epicarchitect.breakbadhabits.detekt.rules

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtNamedFunction

class NoComposableModifier(config: Config) : Rule(
    config,
    "Composable Modifier extension functions cause unnecessary recomposition. " +
        "Use Modifier.Node or a standard modifier instead.",
) {
    override fun visitNamedFunction(function: KtNamedFunction) {
        super.visitNamedFunction(function)
        if (function.annotationEntries.none { it.shortName?.asString() == "Composable" }) return
        val receiverName = function.receiverTypeReference
            ?.text
            ?.removeSuffix("?")
            ?.substringAfterLast('.')
            ?: return
        if (receiverName != "Modifier") return
        report(
            Finding(
                Entity.from(function),
                "Composable Modifier extension functions are not allowed. " +
                    "Use Modifier.Node or a standard modifier instead.",
            ),
        )
    }
}
