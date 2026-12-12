package epicarchitect.breakbadhabits.detekt.rules

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtBlockExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtParenthesizedExpression
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtSimpleNameExpression
import org.jetbrains.kotlin.psi.KtTreeVisitorVoid
import org.jetbrains.kotlin.psi.psiUtil.getParentOfType

class NoSingleUseAlias(config: Config) : Rule(
    config,
    "A local val that only renames a parameter and is used once adds a name without behavior. " +
        "Inline the expression at its usage.",
) {
    override fun visitProperty(property: KtProperty) {
        super.visitProperty(property)
        if (property.parent !is KtBlockExpression || property.isVar || property.hasDelegate()) return
        val initializer = property.initializer ?: return
        if (!initializer.isReferenceChain()) return
        val rootName = initializer.rootName() ?: return
        val function = property.getParentOfType<KtNamedFunction>(strict = true) ?: return
        if (function.valueParameters.none { it.name == rootName }) return
        if (property.usageCount() != 1) return
        report(
            Finding(
                Entity.from(property),
                "Local '${property.name}' only renames '$rootName' and is used once. " +
                    "Inline '$rootName' at the usage.",
            ),
        )
    }

    private fun KtExpression.isReferenceChain(): Boolean = when (this) {
        is KtNameReferenceExpression -> true
        is KtDotQualifiedExpression -> selectorExpression is KtNameReferenceExpression &&
            receiverExpression.isReferenceChain()

        is KtParenthesizedExpression -> expression?.isReferenceChain() == true
        else -> false
    }

    private fun KtExpression.rootName(): String? = when (this) {
        is KtNameReferenceExpression -> getReferencedName()
        is KtDotQualifiedExpression -> receiverExpression.rootName()
        is KtParenthesizedExpression -> expression?.rootName()
        else -> null
    }

    private fun KtProperty.usageCount(): Int {
        val scope = getParentOfType<KtBlockExpression>(strict = true) ?: return -1
        val propertyName = name ?: return -1
        val declaration = this
        var count = 0
        scope.accept(
            object : KtTreeVisitorVoid() {
                override fun visitSimpleNameExpression(expression: KtSimpleNameExpression) {
                    super.visitSimpleNameExpression(expression)
                    val isOwnInitializer =
                        expression.getParentOfType<KtProperty>(strict = true) == declaration
                    if (!isOwnInitializer &&
                        expression.getReferencedName() == propertyName &&
                        expression.textOffset > declaration.textOffset
                    ) {
                        count++
                    }
                }
            },
        )
        return count
    }
}
