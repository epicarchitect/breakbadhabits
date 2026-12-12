package epicarchitect.breakbadhabits.detekt.rules

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtAnnotatedExpression
import org.jetbrains.kotlin.psi.KtBinaryExpression
import org.jetbrains.kotlin.psi.KtBlockExpression
import org.jetbrains.kotlin.psi.KtBreakExpression
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtConstantExpression
import org.jetbrains.kotlin.psi.KtContinueExpression
import org.jetbrains.kotlin.psi.KtDestructuringDeclaration
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtIfExpression
import org.jetbrains.kotlin.psi.KtLabeledExpression
import org.jetbrains.kotlin.psi.KtLambdaExpression
import org.jetbrains.kotlin.psi.KtLoopExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtObjectLiteralExpression
import org.jetbrains.kotlin.psi.KtParenthesizedExpression
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtReturnExpression
import org.jetbrains.kotlin.psi.KtSafeQualifiedExpression
import org.jetbrains.kotlin.psi.KtThrowExpression
import org.jetbrains.kotlin.psi.KtTreeVisitorVoid
import org.jetbrains.kotlin.psi.KtUnaryExpression
import org.jetbrains.kotlin.psi.KtWhenEntry
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType
import org.jetbrains.kotlin.psi.psiUtil.getParentOfType

class NoSelfVisibilityInComposable(config: Config) : Rule(
    config = config,
    description = "Composable functions must not decide whether to show themselves. " +
        "Visibility is decided by the caller.",
) {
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
        val body = bodyBlockExpression ?: return
        val content = body.statements
            .filter { it.isContentCandidate() }
            .map { it.contentKind(this) }
        val hasConditionalContent = content.any { it == Content.CONDITIONAL }
        val hasUnconditionalContent = content.any { it == Content.UNCONDITIONAL }
        if (hasConditionalContent && !hasUnconditionalContent) {
            report(
                Finding(
                    entity = Entity.from(this),
                    message = "Composable function must not wrap all of its content in a conditional. " +
                        "Move the condition to the caller.",
                ),
            )
        }
    }

    private fun KtExpression.contentKind(function: KtNamedFunction): Content = when (this) {
        is KtIfExpression -> conditionalKind(function)

        is KtSafeQualifiedExpression -> callKind(
            calleeName = (selectorExpression as? KtCallExpression)?.calleeExpression?.text,
            conditionalCalls = conditionalScopeCalls,
        )

        is KtDotQualifiedExpression -> callKind(
            calleeName = (selectorExpression as? KtCallExpression)?.calleeExpression?.text,
            conditionalCalls = loopContentCalls,
        )

        is KtCallExpression -> callKind(
            calleeName = calleeExpression?.text,
            conditionalCalls = loopContentCalls,
        )

        is KtLoopExpression -> if (hasUiContent()) Content.CONDITIONAL else Content.NONE

        else -> if (hasUiContent()) Content.UNCONDITIONAL else Content.NONE
    }

    private fun KtIfExpression.conditionalKind(function: KtNamedFunction): Content {
        val binary = condition as? KtBinaryExpression
        val referencedName = binary?.nullCheckedName()
        val rememberedInitializer = function.bodyBlockExpression
            ?.statements
            ?.filterIsInstance<KtProperty>()
            ?.firstOrNull { it.name == referencedName }
            ?.initializer as? KtCallExpression
        val isReadinessGuard = binary?.operationToken == KtTokens.EXCLEQ &&
            rememberedInitializer?.calleeExpression?.text?.startsWith("remember") == true
        if (isReadinessGuard) return Content.SKIP
        val thenContent = then?.hasUiContent() == true
        val elseContent = `else`?.hasUiContent() == true
        return when {
            thenContent && elseContent -> Content.UNCONDITIONAL
            thenContent || elseContent -> Content.CONDITIONAL
            else -> Content.NONE
        }
    }

    private fun KtExpression.callKind(
        calleeName: String?,
        conditionalCalls: Set<String>,
    ): Content {
        val hasContent = hasUiContent()
        return when {
            calleeName in conditionalCalls && hasContent -> Content.CONDITIONAL
            hasContent -> Content.UNCONDITIONAL
            else -> Content.NONE
        }
    }

    private fun KtBinaryExpression.nullCheckedName(): String? {
        val leftName = (left as? KtNameReferenceExpression)?.getReferencedName()
        val rightName = (right as? KtNameReferenceExpression)?.getReferencedName()
        val leftIsNull = (left as? KtConstantExpression)?.text == "null"
        val rightIsNull = (right as? KtConstantExpression)?.text == "null"
        return when {
            leftName != null && rightIsNull -> leftName
            rightName != null && leftIsNull -> rightName
            else -> null
        }
    }

    private fun KtExpression.isContentCandidate(): Boolean = when (this) {
        is KtProperty,
        is KtNamedFunction,
        is KtClassOrObject,
        is KtDestructuringDeclaration,
        is KtReturnExpression,
        is KtBreakExpression,
        is KtContinueExpression,
        is KtThrowExpression,
        is KtBinaryExpression,
        is KtUnaryExpression,
        is KtObjectLiteralExpression,
        is KtLambdaExpression,
        is KtBlockExpression,
        -> false

        is KtLabeledExpression -> baseExpression?.isContentCandidate() == true

        is KtAnnotatedExpression -> baseExpression?.isContentCandidate() == true

        is KtParenthesizedExpression -> expression?.isContentCandidate() == true

        else -> true
    }

    private fun KtExpression.hasUiContent(): Boolean {
        var found = false
        accept(
            object : KtTreeVisitorVoid() {
                override fun visitCallExpression(expression: KtCallExpression) {
                    val name = expression.calleeExpression?.text
                    when {
                        found -> Unit
                        name != null && name.isNonContentCall() -> Unit
                        name != null && name.first().isUpperCase() -> found = true
                        else -> super.visitCallExpression(expression)
                    }
                }
            },
        )
        return found
    }

    private fun String.isNonContentCall(): Boolean = this in nonContentCalls ||
        startsWith("remember") ||
        startsWith("animate") ||
        startsWith("collectAsState")

    private fun KtReturnExpression.isConditionalExit(function: KtNamedFunction): Boolean {
        val block = parent as? KtBlockExpression
        if (block == null) {
            return getParentOfType<KtIfExpression>(strict = true) != null ||
                getParentOfType<KtWhenEntry>(strict = true) != null ||
                getParentOfType<KtLoopExpression>(strict = true) != null
        }
        return block != function.bodyBlockExpression || block.statements.lastOrNull() != this
    }

    private enum class Content {
        CONDITIONAL,
        UNCONDITIONAL,
        NONE,
        SKIP,
    }

    private companion object {
        private val conditionalScopeCalls = setOf("let", "run", "apply", "also")
        private val loopContentCalls = setOf("forEach", "repeat")
        private val nonContentCalls = setOf(
            "LaunchedEffect",
            "DisposableEffect",
            "SideEffect",
            "produceState",
            "derivedStateOf",
            "snapshotFlow",
            "movableContentOf",
        )
    }
}
