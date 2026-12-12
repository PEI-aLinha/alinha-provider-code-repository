package pt.alinha.coderepository.internal.assistant

import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import pt.alinha.coderepository.internal.ConnectionService
import pt.alinha.coderepository.internal.EvidenceView
import pt.alinha.coderepository.internal.domain.ConnectionStatus
import pt.alinha.coderepository.internal.domain.Outcome
import pt.alinha.core.aigateway.AssistantCaller
import pt.alinha.core.aigateway.AssistantFact
import pt.alinha.core.aigateway.AssistantPermissionSpec
import pt.alinha.core.aigateway.AssistantTool
import pt.alinha.core.aigateway.AssistantToolResult
import pt.alinha.core.aigateway.AssistantToolSpec
import pt.alinha.core.tenant.TenantContext
import java.time.LocalDate
import java.time.ZoneId

internal val LISBON: ZoneId = ZoneId.of("Europe/Lisbon")
internal val CODE_REPOSITORY_READ = AssistantPermissionSpec("code-repository", "read")

internal val HOSTS = mapOf("github" to "GitHub", "gitlab" to "GitLab")
internal val AUTHS = mapOf("app" to "aplicação aLinha", "token" to "token só de leitura")
internal val CHECKS = mapOf(
    "branch_protection" to "Proteção do ramo principal",
    "required_reviews" to "Revisões obrigatórias",
    "dependency_alerts" to "Alertas de dependências",
    "secret_scanning" to "Deteção de segredos",
)
internal const val CRITICAL_OR_HIGH = "openCriticalOrHigh"

/**
 * What the provider shows about the organization (ADR 0023), as `GET /api/code-repository/connection` and `/evidence`
 * show it to whoever reads it (`code-repository:read`): whether a repository host is connected, which kind and how, the
 * state and date of the last collection, and per check how many repositories pass, fail or could not be seen. Never the
 * token, the account or repository names, commit authors, nor the evidence's own details beyond a count of open
 * critical or high dependency alerts.
 */
@Component
class GetCodeRepositoryStatusTool(
    private val service: ConnectionService,
    private val tenants: TenantContext,
) : AssistantTool {
    override val spec = AssistantToolSpec(
        name = "get_code_repository_status",
        label = "Repositório de código",
        description = "Whether the organization's code repository (GitHub or GitLab) is connected, the state and date " +
            "of the last collection, and per check (branch protection, required reviews, dependency alerts, secret " +
            "scanning) how many repositories pass, fail or could not be checked. No repository names, people or contents.",
        permission = CODE_REPOSITORY_READ,
    )

    @Transactional(readOnly = true)
    override fun call(caller: AssistantCaller, args: Map<String, Any?>): AssistantToolResult? {
        if (!caller.can(CODE_REPOSITORY_READ.resource, CODE_REPOSITORY_READ.action)) return null
        if (runCatching { tenants.current() }.getOrNull() != caller.tenant) return null
        val connection = service.connection()
            ?: return AssistantToolResult(listOf(AssistantFact("Repositório de código", "não ligado")))
        val host = HOSTS[connection.host] ?: "outro servidor"
        val auth = AUTHS[connection.auth] ?: "outro acesso"
        val state = when (connection.status) {
            ConnectionStatus.PENDING -> "em curso"
            ConnectionStatus.ACTIVE -> "concluída"
            ConnectionStatus.FAILED -> "falhou" + (connection.lastError?.let { " ($it)" } ?: "")
        }
        val facts = mutableListOf(
            AssistantFact("Ligação", "ligado: $host, $auth"),
            AssistantFact("Repositórios indicados", connection.repositories.size.toString()),
            AssistantFact("Estado da última recolha", state),
            AssistantFact("Última recolha concluída", connection.lastCollectedAt?.let { LocalDate.ofInstant(it, LISBON).toString() } ?: "ainda nenhuma"),
        )
        if (connection.truncated) facts += AssistantFact("Âmbito", "só os primeiros repositórios da conta foram verificados")
        facts += checkFacts(service.latestEvidence())
        return AssistantToolResult(facts)
    }

    private fun checkFacts(evidence: List<EvidenceView>): List<AssistantFact> =
        evidence.groupBy { it.check }.toSortedMap().map { (check, rows) ->
            val counts = Outcome.entries.associateWith { outcome -> rows.count { it.outcome == outcome } }
            val alerts = if (check == "dependency_alerts") {
                rows.sumOf { (it.details[CRITICAL_OR_HIGH] as? Number)?.toInt() ?: 0 }.takeIf { it > 0 }
                    ?.let { "; alertas críticos ou altos em aberto: $it" }
            } else {
                null
            }
            AssistantFact(
                CHECKS[check] ?: "Verificação",
                "${counts.getValue(Outcome.PASS)} em conformidade, ${counts.getValue(Outcome.FAIL)} em falha, " +
                    "${counts.getValue(Outcome.UNKNOWN)} sem acesso" + (alerts ?: ""),
            )
        }
}
