package epicarchitect.breakbadhabits.detekt.rules

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtBlockExpression
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtParenthesizedExpression
import org.jetbrains.kotlin.psi.KtQualifiedExpression
import org.jetbrains.kotlin.psi.KtReturnExpression
import org.jetbrains.kotlin.psi.KtSafeQualifiedExpression
import org.jetbrains.kotlin.psi.KtThisExpression

class NoCallProxy(config: Config) : Rule(
    config,
    "A function whose whole body calls another entity is a proxy layer. " +
        "Inline the call or add behavior.",
) {
    override fun visitNamedFunction(function: KtNamedFunction) {
        super.visitNamedFunction(function)
        if (!function.canBeProxy()) return
        val call = function.singleCall() ?: return
        if (!function.passesArguments(call)) return
        report(
            Finding(
                Entity.from(function),
                "Function '${function.name}' only delegates to '${call.calleeExpression?.text}'. " +
                    "Inline the call or add behavior.",
            ),
        )
    }

    private fun KtNamedFunction.canBeProxy(): Boolean =
        name != null &&
            !hasModifier(KtTokens.OVERRIDE_KEYWORD) &&
            !hasModifier(KtTokens.OPERATOR_KEYWORD) &&
            !hasModifier(KtTokens.ACTUAL_KEYWORD) &&
            annotationEntries.none { it.shortName?.asString() in ignoredAnnotations }

    private fun KtNamedFunction.singleCall(): KtCallExpression? =
        bodyExpression?.singleCall()

    private fun KtExpression.singleCall(): KtCallExpression? = when (this) {
        is KtBlockExpression -> statements.singleOrNull()?.singleCall()
        is KtReturnExpression -> returnedExpression?.singleCall()
        is KtParenthesizedExpression -> expression?.singleCall()
        is KtDotQualifiedExpression -> (selectorExpression as? KtCallExpression)?.takeIf { it.isBodyCall() }
        is KtSafeQualifiedExpression -> (selectorExpression as? KtCallExpression)?.takeIf { it.isBodyCall() }
        is KtCallExpression -> takeIf { it.isBodyCall() }
        else -> null
    }

    private fun KtCallExpression.isBodyCall(): Boolean =
        calleeExpression?.text?.firstOrNull()?.isUpperCase() != true

    private fun KtExpression.isSimpleReference(): Boolean = when (this) {
        is KtNameReferenceExpression -> true
        is KtThisExpression -> true
        is KtDotQualifiedExpression -> selectorExpression is KtNameReferenceExpression &&
            receiverExpression.isSimpleReference()

        is KtParenthesizedExpression -> expression?.isSimpleReference() == true
        else -> false
    }

    private fun KtNamedFunction.passesArguments(call: KtCallExpression): Boolean {
        if (call.lambdaArguments.isNotEmpty()) return false
        if (call.typeArgumentList != null) return false
        val receiver = (call.parent as? KtQualifiedExpression)
            ?.takeIf { it.selectorExpression == call }
            ?.receiverExpression
        if (receiver == null && call.calleeExpression?.text == name) return false
        if (receiver?.text == "this" && call.calleeExpression?.text == name) return false
        if (receiver != null && !receiver.isSimpleReference()) return false
        val parameterNames = valueParameters.mapNotNull { it.name }.toSet()
        val argumentNames = call.valueArguments.mapNotNull { argument ->
            val expression = argument.getArgumentExpression()
            (expression as? KtNameReferenceExpression)?.getReferencedName()
        }
        return argumentNames.size == call.valueArguments.size &&
            argumentNames.toSet() == parameterNames
    }

    private companion object {
        private val ignoredAnnotations = setOf(
            "Composable",
            "Preview",
            "ColumnTypeConverter",
        )
    }
}
