package epicarchitect.breakbadhabits.detekt.rules

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtBlockExpression
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtIfExpression
import org.jetbrains.kotlin.psi.KtLoopExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtReturnExpression
import org.jetbrains.kotlin.psi.KtWhenEntry
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType
import org.jetbrains.kotlin.psi.psiUtil.getParentOfType

class NoSelfVisibilityInComposable(config: Config) : Rule(
    config = config,
    description = "Composable functions must not decide whether to show themselves. " +
        "Visibility is decided by the caller.",
) {
    private lateinit var contentAnalyzer: ComposableContentAnalyzer

    override fun preVisit(root: KtFile) {
        super.preVisit(root)
        contentAnalyzer = ComposableContentAnalyzer(root)
    }

    override fun visitNamedFunction(function: KtNamedFunction) {
        super.visitNamedFunction(function)
        val isComposableUnit = function.annotationEntries.any { it.shortName?.asString() == "Composable" } &&
            function.hasBlockBody() &&
            (function.typeReference?.text?.let { it == "Unit" || it == "kotlin.Unit" } ?: true)
        if (!isComposableUnit) return
        if (!function.reportConditionalReturns()) function.reportConditionalContent()
    }

    private fun KtNamedFunction.reportConditionalReturns(): Boolean {
        var hasFinding = false
        bodyBlockExpression
            ?.collectDescendantsOfType<KtReturnExpression>()
            .orEmpty()
            .filter { it.labeledExpression == null }
            .filter { it.getParentOfType<KtNamedFunction>(strict = true) == this }
            .filter { it.isConditionalExit(this) }
            .forEach { expression ->
                hasFinding = true
                report(
                    Finding(
                        entity = Entity.from(expression),
                        message = "Composable function must not guard its visibility with an early return. " +
                            "Move the check to the caller.",
                    ),
                )
            }
        return hasFinding
    }

    private fun KtNamedFunction.reportConditionalContent() {
        if (!contentAnalyzer.hasSelfVisibility(this)) return
        report(
            Finding(
                entity = Entity.from(this),
                message = "Composable function must not decide whether its content is shown. " +
                    "Move the visibility condition to the caller.",
            ),
        )
    }

    private fun KtReturnExpression.isConditionalExit(function: KtNamedFunction): Boolean {
        val block = parent as? KtBlockExpression
        if (block == null) {
            return getParentOfType<KtIfExpression>(strict = true) != null ||
                getParentOfType<KtWhenEntry>(strict = true) != null ||
                getParentOfType<KtLoopExpression>(strict = true) != null
        }
        return block != function.bodyBlockExpression || block.statements.lastOrNull() != this
    }
}
