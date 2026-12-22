package epicarchitect.breakbadhabits.detekt.rules

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtBlockExpression
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtParameter
import org.jetbrains.kotlin.psi.KtProperty

class NoContentDescription(config: Config) : Rule(
    config = config,
    description = "TalkBack is not supported: controls are labeled by visible text. " +
        "Do not add contentDescription to own APIs and pass null to standard icons.",
) {
    override fun visitParameter(parameter: KtParameter) {
        super.visitParameter(parameter)
        if (parameter.name != "contentDescription") return
        report(Finding(entity = Entity.from(parameter), message = Message))
    }

    override fun visitProperty(property: KtProperty) {
        super.visitProperty(property)
        if (property.name != "contentDescription") return
        if (property.parent is KtBlockExpression) return
        report(Finding(entity = Entity.from(property), message = Message))
    }

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val calleeName = expression.calleeExpression?.text
        expression.valueArguments.forEachIndexed { index, argument ->
            val isContentDescription = when (argument.getArgumentName()?.asName?.asString()) {
                "contentDescription" -> true
                null -> index == 1 && calleeName in positionalContentDescriptionCalls
                else -> false
            }
            if (!isContentDescription) return@forEachIndexed
            if (argument.getArgumentExpression()?.text == "null") return@forEachIndexed
            report(Finding(entity = Entity.from(argument), message = Message))
        }
    }

    private companion object {
        private val positionalContentDescriptionCalls = setOf(
            "Icon",
            "Image",
        )

        private const val Message =
            "contentDescription is not allowed: use visible text instead and pass null to standard icons."
    }
}
