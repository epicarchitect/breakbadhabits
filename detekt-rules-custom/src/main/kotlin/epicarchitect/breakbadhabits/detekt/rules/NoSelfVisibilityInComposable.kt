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
    config,
    "Composable functions must not decide whether to show themselves. Visibility is decided by the caller.",
) {
    override fun visitNamedFunction(function: KtNamedFunction) {
        super.visitNamedFunction(function)
        if (!function.isComposableUnit()) return
        if (!function.reportConditionalReturns()) function.reportConditionalContent()
    }

    private fun KtNamedFunction.isComposableUnit(): Boolean =
        annotationEntries.any { it.shortName?.asString() == "Composable" } &&
            hasBlockBody() &&
            returnsUnit()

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
                        Entity.from(expression),
                        "Composable function must not guard its visibility with an early return. " +
                            "Move the check to the caller.",
                    ),
                )
            }
        return hasFinding
    }

    private fun KtNamedFunction.reportConditionalContent() {
        val body = bodyBlockExpression ?: return
        var hasConditionalContent = false
        var hasUnconditionalContent = false

        body.statements.forEach { statement ->
            if (!statement.isContentCandidate()) return@forEach
            when (statement) {
                is KtIfExpression -> {
                    if (statement.isStateReadinessGuard(this)) return@forEach
                    val thenContent = statement.then?.hasUiContent() == true
                    val elseContent = statement.`else`?.hasUiContent() == true
                    if (thenContent && elseContent) {
                        hasUnconditionalContent = true
                    } else if (thenContent || elseContent) {
                        hasConditionalContent = true
                    }
                }

                is KtSafeQualifiedExpression -> {
                    val callName = (statement.selectorExpression as? KtCallExpression)
                        ?.calleeExpression
                        ?.text
                    if (callName in conditionalScopeCalls && statement.hasUiContent()) {
                        hasConditionalContent = true
                    } else if (statement.hasUiContent()) {
                        hasUnconditionalContent = true
                    }
                }

                is KtDotQualifiedExpression -> {
                    val callName = (statement.selectorExpression as? KtCallExpression)
                        ?.calleeExpression
                        ?.text
                    if (callName in loopContentCalls && statement.hasUiContent()) {
                        hasConditionalContent = true
                    } else if (statement.hasUiContent()) {
                        hasUnconditionalContent = true
                    }
                }

                is KtCallExpression -> {
                    if (statement.calleeExpression?.text in loopContentCalls && statement.hasUiContent()) {
                        hasConditionalContent = true
                    } else if (statement.hasUiContent()) {
                        hasUnconditionalContent = true
                    }
                }

                is KtLoopExpression -> if (statement.hasUiContent()) hasConditionalContent = true
                else -> if (statement.hasUiContent()) hasUnconditionalContent = true
            }
        }

        if (hasConditionalContent && !hasUnconditionalContent) {
            report(
                Finding(
                    Entity.from(this),
                    "Composable function must not wrap all of its content in a conditional. " +
                        "Move the condition to the caller.",
                ),
            )
        }
    }

    private fun KtIfExpression.isStateReadinessGuard(function: KtNamedFunction): Boolean {
        val binary = condition as? KtBinaryExpression ?: return false
        if (binary.operationToken != KtTokens.EXCLEQ) return false
        val referencedName = binary.nullCheckedName() ?: return false
        val stateProperty = function.bodyBlockExpression
            ?.statements
            ?.filterIsInstance<KtProperty>()
            ?.firstOrNull { it.name == referencedName }
            ?: return false
        val initializer = stateProperty.initializer as? KtCallExpression ?: return false
        return initializer.calleeExpression?.text?.startsWith("remember") == true
    }

    private fun KtBinaryExpression.nullCheckedName(): String? {
        val leftName = (left as? KtNameReferenceExpression)?.getReferencedName()
        if (leftName != null && (right as? KtConstantExpression)?.text == "null") return leftName
        val rightName = (right as? KtNameReferenceExpression)?.getReferencedName()
        if (rightName != null && (left as? KtConstantExpression)?.text == "null") return rightName
        return null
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
                    if (found) return
                    val name = expression.calleeExpression?.text
                    if (name != null && name.isNonContentCall()) return
                    if (name != null && name.first().isUpperCase()) {
                        found = true
                        return
                    }
                    super.visitCallExpression(expression)
                }
            },
        )
        return found
    }

    private fun String.isNonContentCall(): Boolean =
        this in nonContentCalls ||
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

    private fun KtNamedFunction.returnsUnit(): Boolean =
        typeReference?.text?.let { it == "Unit" || it == "kotlin.Unit" } ?: true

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
