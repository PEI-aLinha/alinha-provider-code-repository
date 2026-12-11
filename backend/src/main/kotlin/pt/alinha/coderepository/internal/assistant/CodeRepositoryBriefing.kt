package pt.alinha.coderepository.internal.assistant

import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import pt.alinha.coderepository.internal.ConnectionService
import pt.alinha.coderepository.internal.domain.ConnectionStatus
import pt.alinha.coderepository.internal.domain.Outcome
import pt.alinha.core.aigateway.AssistantBriefingProvider
import pt.alinha.core.aigateway.AssistantCaller
import pt.alinha.core.aigateway.BriefingAction
import pt.alinha.core.aigateway.BriefingItem
import pt.alinha.core.aigateway.BriefingSection
import pt.alinha.core.aigateway.BriefingStatus
import pt.alinha.core.tenant.TenantContext
import java.time.LocalDate

/**
 * The code repository's part of the consultant's briefing (ADR 0024), as `GET /api/code-repository/connection` and
 * `/evidence` show it to whoever reads it (`code-repository:read`): connected or not, the state and date of the last
 * collection and, per check, how many repositories pass, fail or could not be seen. Never the token, the account or
 * repository names, authors or evidence details.
 */
@Component
class CodeRepositoryBriefing(
    private val service: ConnectionService,
    private val tenants: TenantContext,
) : AssistantBriefingProvider {
    override val id = "code-repository"
    override val order = 40

    @Transactional(readOnly = true)
    override fun briefingFor(caller: AssistantCaller): BriefingSection? {
        if (!caller.can(CODE_REPOSITORY_READ.resource, CODE_REPOSITORY_READ.action)) return null
        if (runCatching { tenants.current() }.getOrNull() != caller.tenant) return null
        val connection = service.connection()
            ?: return BriefingSection(
                id, TITLE, BriefingStatus.NONE, listOf(BriefingItem("Ligação", "não ligado", ROUTE)),
                listOf(
                    BriefingAction(
                        "Ligar o repositório de código",
                        "Sem ligação não há evidência da proteção do ramo principal, das revisões nem dos alertas de dependências.",
                        ROUTE, PRIORITY_CONNECT,
                    ),
                ),
            )
        val evidence = service.latestEvidence()
        val counts = evidence.groupBy { it.check }.toSortedMap().map { (check, rows) ->
            Triple(check, rows.count { it.outcome == Outcome.PASS }, rows.count { it.outcome == Outcome.FAIL }) to
                rows.count { it.outcome == Outcome.UNKNOWN }
        }
        val failing = counts.sumOf { it.first.third }
        val state = when (connection.status) {
            ConnectionStatus.PENDING -> "em curso"
            ConnectionStatus.ACTIVE -> "concluída"
            ConnectionStatus.FAILED -> "falhou" + (connection.lastError?.let { " ($it)" } ?: "")
        }
        val items = listOf(
            BriefingItem("Ligação", "ligado: ${HOSTS[connection.host] ?: "outro servidor"}, ${AUTHS[connection.auth] ?: "outro acesso"}", ROUTE),
            BriefingItem("Estado da última recolha", state, ROUTE),
            BriefingItem(
                "Última recolha concluída",
                connection.lastCollectedAt?.let { LocalDate.ofInstant(it, LISBON).toString() } ?: "ainda nenhuma", ROUTE,
            ),
        ) + counts.map { (triple, unknown) ->
            BriefingItem(
                CHECKS[triple.first] ?: "Verificação",
                "${triple.second} em conformidade, ${triple.third} em falha, $unknown sem acesso", ROUTE,
            )
        }
        val actions = listOfNotNull(
            BriefingAction(
                "Resolver a falha da recolha do repositório",
                "A última recolha falhou${connection.lastError?.let { " ($it)" } ?: ""}.", ROUTE, PRIORITY_FAILED,
            ).takeIf { connection.status == ConnectionStatus.FAILED },
            BriefingAction(
                "Rever as verificações do repositório em falha",
                "$failing verificação(ões) em falha na última recolha.", ROUTE, PRIORITY_CHECKS,
            ).takeIf { failing > 0 },
        )
        val status = if (connection.status == ConnectionStatus.FAILED || failing > 0) BriefingStatus.ATTENTION else BriefingStatus.OK
        return BriefingSection(id, TITLE, status, items, actions)
    }

    private companion object {
        const val TITLE = "Repositório de código"
        const val ROUTE = "integrations/code-repository"
        const val PRIORITY_FAILED = 30
        const val PRIORITY_CHECKS = 40
        const val PRIORITY_CONNECT = 55
    }
}
