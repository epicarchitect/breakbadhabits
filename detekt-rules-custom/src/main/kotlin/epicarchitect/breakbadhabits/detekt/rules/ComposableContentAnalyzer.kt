package epicarchitect.breakbadhabits.detekt.rules

import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtBinaryExpression
import org.jetbrains.kotlin.psi.KtBlockExpression
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtConstantExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtIfExpression
import org.jetbrains.kotlin.psi.KtLoopExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtQualifiedExpression
import org.jetbrains.kotlin.psi.KtWhenExpression
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType

internal enum class ComposableContent {
    NONE,
    CONDITIONAL,
    UNCONDITIONAL,
}

internal class ComposableContentAnalyzer(file: KtFile) {
    private val activeFunctions = mutableSetOf<KtNamedFunction>()

    internal val localComposables: Map<String, List<KtNamedFunction>> = file
        .collectDescendantsOfType<KtNamedFunction>()
        .filter { function ->
            function.annotationEntries.any { it.shortName?.asString() == "Composable" }
        }
        .groupBy { it.name.orEmpty() }

    fun hasSelfVisibility(function: KtNamedFunction): Boolean {
        val conditionalContent = analyze(function) == ComposableContent.CONDITIONAL ||
            function.bodyBlockExpression?.statements?.any { statement ->
                statement is KtWhenExpression &&
                    analyzeExpression(expression = statement, function = function) == ComposableContent.CONDITIONAL
            } == true
        return conditionalContent
    }

    fun analyze(function: KtNamedFunction): ComposableContent {
        if (!activeFunctions.add(function)) return ComposableContent.UNCONDITIONAL
        return try {
            val body = function.bodyBlockExpression
            if (body == null) {
                ComposableContent.NONE
            } else {
                analyzeStatements(
                    statements = body.statements,
                    function = function,
                )
            }
        } finally {
            activeFunctions.remove(function)
        }
    }

    fun analyzeExpression(
        expression: KtExpression,
        function: KtNamedFunction,
    ): ComposableContent = when (val unwrapped = expression.unwrapped()) {
        is KtBlockExpression -> analyzeStatements(
            statements = unwrapped.statements,
            function = function,
        )

        is KtIfExpression -> analyzeIf(expression = unwrapped, function = function)

        is KtWhenExpression -> analyzeWhen(expression = unwrapped, function = function)

        is KtQualifiedExpression -> analyzeQualified(expression = unwrapped, function = function)

        is KtCallExpression -> analyzeCall(call = unwrapped, function = function, receiver = null)

        is KtLoopExpression -> analyzeLoop(expression = unwrapped, function = function)

        else -> ComposableContent.NONE
    }

    private fun analyzeStatements(
        statements: List<KtExpression>,
        function: KtNamedFunction,
    ): ComposableContent = statements.fold(ComposableContent.NONE) { accumulator, statement ->
        val kind = analyzeExpression(expression = statement, function = function)
        when {
            accumulator == ComposableContent.UNCONDITIONAL || kind == ComposableContent.UNCONDITIONAL ->
                ComposableContent.UNCONDITIONAL

            accumulator == ComposableContent.CONDITIONAL || kind == ComposableContent.CONDITIONAL ->
                ComposableContent.CONDITIONAL

            else -> ComposableContent.NONE
        }
    }

    private fun analyzeIf(
        expression: KtIfExpression,
        function: KtNamedFunction,
    ): ComposableContent {
        if (expression.isReadinessGuard(function)) return ComposableContent.NONE
        val thenKind = expression.then?.let {
            analyzeExpression(expression = it, function = function)
        } ?: ComposableContent.NONE
        val elseKind = expression.`else`?.let {
            analyzeExpression(expression = it, function = function)
        } ?: ComposableContent.NONE
        val hasThen = thenKind != ComposableContent.NONE
        val hasElse = elseKind != ComposableContent.NONE
        return when {
            hasThen && hasElse -> ComposableContent.UNCONDITIONAL
            hasThen || hasElse -> ComposableContent.CONDITIONAL
            else -> ComposableContent.NONE
        }
    }

    private fun analyzeWhen(
        expression: KtWhenExpression,
        function: KtNamedFunction,
    ): ComposableContent {
        val entryKinds = expression.entries.map { entry ->
            entry.expression?.let {
                analyzeExpression(expression = it, function = function)
            } ?: ComposableContent.NONE
        }
        return when {
            entryKinds.all { it == ComposableContent.NONE } -> ComposableContent.NONE

            expression.subjectExpression == null && expression.entries.none { it.isElse } ->
                ComposableContent.CONDITIONAL

            entryKinds.any { it == ComposableContent.NONE } -> ComposableContent.CONDITIONAL

            else -> ComposableContent.UNCONDITIONAL
        }
    }

    private fun KtIfExpression.isReadinessGuard(function: KtNamedFunction): Boolean {
        val binary = condition as? KtBinaryExpression
        val leftName = (binary?.left as? KtNameReferenceExpression)?.getReferencedName()
        val rightName = (binary?.right as? KtNameReferenceExpression)?.getReferencedName()
        val name = when {
            binary?.operationToken != KtTokens.EXCLEQ -> null
            leftName != null && (binary.right as? KtConstantExpression)?.text == "null" -> leftName
            rightName != null && (binary.left as? KtConstantExpression)?.text == "null" -> rightName
            else -> null
        }
        val initializer = name?.let { checkedName ->
            function.bodyBlockExpression
                ?.statements
                ?.filterIsInstance<KtProperty>()
                ?.firstOrNull { it.name == checkedName }
                ?.initializer as? KtCallExpression
        }
        return initializer?.calleeExpression?.text?.startsWith("remember") == true
    }
}
