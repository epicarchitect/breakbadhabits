package epicarchitect.breakbadhabits.detekt.rules

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtAnnotated
import org.jetbrains.kotlin.psi.KtClass
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtConstructor
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtParameter
import org.jetbrains.kotlin.psi.psiUtil.getParentOfType

class NoDefaultArguments(config: Config) : Rule(
    config,
    "Default arguments hide dependencies and behavior. Pass values explicitly; " +
        "Compose UI components and serialization models keep their contract defaults.",
) {
    override fun visitParameter(parameter: KtParameter) {
        super.visitParameter(parameter)
        if (!parameter.hasDefaultValue()) return
        if (parameter.isContractDefault()) return
        report(
            Finding(
                Entity.from(parameter),
                "Default argument is not allowed. Pass the value explicitly from the caller.",
            ),
        )
    }

    private fun KtParameter.isContractDefault(): Boolean {
        val function = parent?.parent as? KtNamedFunction
        if (function != null) {
            return function.hasModifier(KtTokens.OVERRIDE_KEYWORD) ||
                function.hasAnnotation("Composable")
        }
        val constructor = parent?.parent as? KtConstructor<*> ?: return false
        val owner = constructor.getParentOfType<KtClassOrObject>(strict = true) ?: return false
        return owner is KtClass &&
            (owner.isAnnotation() || owner.hasAnnotation("Serializable"))
    }

    private fun KtAnnotated.hasAnnotation(name: String): Boolean =
        annotationEntries.any { it.shortName?.asString() == name }
}
