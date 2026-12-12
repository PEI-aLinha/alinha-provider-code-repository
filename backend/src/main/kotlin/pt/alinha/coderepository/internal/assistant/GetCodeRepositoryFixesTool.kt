package pt.alinha.coderepository.internal.assistant

import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import pt.alinha.coderepository.internal.ConnectionService
import pt.alinha.coderepository.internal.domain.Outcome
import pt.alinha.core.aigateway.AssistantCaller
import pt.alinha.core.aigateway.AssistantContextSection
import pt.alinha.core.aigateway.AssistantFact
import pt.alinha.core.aigateway.AssistantTool
import pt.alinha.core.aigateway.AssistantToolResult
import pt.alinha.core.aigateway.AssistantToolSpec
import pt.alinha.core.tenant.TenantContext

/** Most serious first: exposed secrets and known vulnerable libraries before the branch rules. */
private val SEVERITY_ORDER = listOf("secret_scanning", "dependency_alerts", "branch_protection", "required_reviews")

/**
 * How to fix what currently fails (ADR 0023): for each check that fails on at least one repository, the provider's
 * written remediation (what / why / how, `api.RemediationGuide`) and how many repositories fail it. The text is ours,
 * deterministic and not generated; the assistant explains it and the person decides. Same permission and privacy rules
 * as [GetCodeRepositoryStatusTool]: only check labels and counts, never repository or account names, the token or the
 * evidence's details. Null when the caller may not see it or nothing fails.
 */
@Component
class GetCodeRepositoryFixesTool(
    private val service: ConnectionService,
    private val tenants: TenantContext,
) : AssistantTool {
    override val spec = AssistantToolSpec(
        name = "get_code_repository_fixes",
        label = "Correções do repositório de código",
        description = "How to fix the code repository checks that currently fail (branch protection, required reviews, " +
            "dependency alerts, secret scanning): per failing check, how many repositories fail it and the written " +
            "remediation (what, why, how). Use it when asked how to fix or improve the repository's security. No " +
            "repository names, people or contents.",
        permission = CODE_REPOSITORY_READ,
    )

    @Transactional(readOnly = true)
    override fun call(caller: AssistantCaller, args: Map<String, Any?>): AssistantToolResult? {
        if (!caller.can(CODE_REPOSITORY_READ.resource, CODE_REPOSITORY_READ.action)) return null
        if (runCatching { tenants.current() }.getOrNull() != caller.tenant) return null
        if (service.connection() == null) return null
        val failing = service.latestEvidence().filter { it.outcome == Outcome.FAIL }
            .groupBy { it.check }
            .filterValues { rows -> rows.any { it.remediation != null } }
            .toList()
            .sortedWith(compareBy({ rank(it.first) }, { -it.second.size }, { it.first }))
        if (failing.isEmpty()) return null
        val max = AssistantContextSection.MAX_FACTS
        val shown = if (failing.size > max) failing.take(max - 1) else failing
        val facts = shown.map { (check, rows) ->
            val fix = rows.firstNotNullOf { it.remediation }
            AssistantFact(
                CHECKS[check] ?: "Verificação",
                "${rows.size} repositório(s) em falha. ${fix.what} Porquê: ${fix.why} Como corrigir: ${fix.how}",
            )
        }
        val more = failing.size - shown.size
        return AssistantToolResult(if (more > 0) facts + AssistantFact("Outras verificações em falha", "mais $more, não mostradas") else facts)
    }

    private fun rank(check: String) = SEVERITY_ORDER.indexOf(check).let { if (it < 0) SEVERITY_ORDER.size else it }
}
