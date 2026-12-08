package epicarchitect.breakbadhabits.detekt.rules

import dev.detekt.api.RuleSet
import dev.detekt.api.RuleSetId
import dev.detekt.api.RuleSetProvider

class ProjectRuleSetProvider : RuleSetProvider {
    override val ruleSetId = RuleSetId("Custom")

    override fun instance(): RuleSet =
        RuleSet(
            ruleSetId,
            listOf(
                ::NoComposableModifier,
                ::NoSelfVisibilityInComposable,
                ::NoResultAsErrorContract,
                ::NoDefaultArguments,
                ::NoCleanArchitecture,
                ::NoCallProxy,
                ::NoSingleUseAlias,
                ::NoContentDescription,
                ::NoDeviceChecks,
                ::PreviewRequired,
            ),
        )
}
