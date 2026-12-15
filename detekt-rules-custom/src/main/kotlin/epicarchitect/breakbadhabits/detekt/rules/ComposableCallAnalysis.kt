package epicarchitect.breakbadhabits.detekt.rules

import org.jetbrains.kotlin.psi.KtAnnotatedExpression
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtLabeledExpression
import org.jetbrains.kotlin.psi.KtLambdaExpression
import org.jetbrains.kotlin.psi.KtLoopExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtParenthesizedExpression
import org.jetbrains.kotlin.psi.KtQualifiedExpression
import org.jetbrains.kotlin.psi.KtSafeQualifiedExpression

internal fun ComposableContentAnalyzer.analyzeQualified(
    expression: KtQualifiedExpression,
    function: KtNamedFunction,
): ComposableContent {
    val selector = expression.selectorExpression
    val kind = when {
        selector == null -> ComposableContent.NONE

        selector is KtCallExpression -> analyzeCall(
            call = selector,
            function = function,
            receiver = expression.receiverExpression,
        )

        else -> analyzeExpression(expression = selector, function = function)
    }
    return if (expression is KtSafeQualifiedExpression && kind != ComposableContent.NONE) {
        ComposableContent.CONDITIONAL
    } else {
        kind
    }
}

internal fun ComposableContentAnalyzer.analyzeLoop(
    expression: KtLoopExpression,
    function: KtNamedFunction,
): ComposableContent {
    val body = expression.body ?: return ComposableContent.NONE
    return if (analyzeExpression(expression = body, function = function) == ComposableContent.NONE) {
        ComposableContent.NONE
    } else {
        ComposableContent.CONDITIONAL
    }
}

internal fun ComposableContentAnalyzer.analyzeCall(
    call: KtCallExpression,
    function: KtNamedFunction,
    receiver: KtExpression?,
): ComposableContent {
    val name = call.calleeExpression?.text
    return when {
        name == null || name.isNonContentCall() -> ComposableContent.NONE

        else -> resolveLocalCall(name = name, function = function, receiver = receiver)
            ?: analyzeKnownCall(name = name, call = call, function = function)
    }
}

private fun ComposableContentAnalyzer.resolveLocalCall(
    name: String,
    function: KtNamedFunction,
    receiver: KtExpression?,
): ComposableContent? = when {
    receiver != null -> null

    function.valueParameters.any { it.name == name } -> ComposableContent.UNCONDITIONAL

    else -> localComposables[name]
        ?.singleOrNull()
        ?.let { localFunction ->
            if (analyze(localFunction) == ComposableContent.NONE) {
                ComposableContent.NONE
            } else {
                ComposableContent.UNCONDITIONAL
            }
        }
}

private fun ComposableContentAnalyzer.analyzeKnownCall(
    name: String,
    call: KtCallExpression,
    function: KtNamedFunction,
): ComposableContent {
    val lambdaKinds = if (name in conditionalScopeCalls || name in loopContentCalls) {
        lambdaContentKinds(call = call, function = function)
    } else {
        emptyList()
    }
    return when {
        name in conditionalScopeCalls -> lambdaKinds.firstOrNull() ?: ComposableContent.NONE

        name in loopContentCalls ->
            if (lambdaKinds.isEmpty()) ComposableContent.NONE else ComposableContent.CONDITIONAL

        name.first().isUpperCase() -> ComposableContent.UNCONDITIONAL

        else -> ComposableContent.NONE
    }
}

private fun ComposableContentAnalyzer.lambdaContentKinds(
    call: KtCallExpression,
    function: KtNamedFunction,
): List<ComposableContent> = call.lambdaArguments.mapNotNull { argument ->
    val lambda = argument.getArgumentExpression() as? KtLambdaExpression ?: return@mapNotNull null
    val body = lambda.bodyExpression ?: return@mapNotNull null
    analyzeExpression(expression = body, function = function).takeIf { it != ComposableContent.NONE }
}

internal fun KtExpression.unwrapped(): KtExpression = when (this) {
    is KtLabeledExpression -> baseExpression?.unwrapped() ?: this
    is KtAnnotatedExpression -> baseExpression?.unwrapped() ?: this
    is KtParenthesizedExpression -> expression?.unwrapped() ?: this
    else -> this
}

private fun String.isNonContentCall(): Boolean = this in nonContentCalls ||
    startsWith("remember") ||
    startsWith("animate") ||
    startsWith("collectAsState")

private val conditionalScopeCalls = setOf("let", "run", "apply", "also", "with")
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
