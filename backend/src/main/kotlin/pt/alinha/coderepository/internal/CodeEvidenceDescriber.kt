package pt.alinha.coderepository.internal

import org.springframework.stereotype.Component
import pt.alinha.coderepository.CodeRepositoryPlugin
import pt.alinha.coderepository.api.RemediationGuide
import pt.alinha.coderepository.internal.domain.Outcome
import pt.alinha.pluginapi.EvidenceDescriber
import pt.alinha.pluginapi.EvidenceDescription
import java.util.UUID

/** Lets features describe this plugin's evidence without depending on it (plugin-api `EvidenceDescriber`). */
@Component
class CodeEvidenceDescriber(private val service: ConnectionService) : EvidenceDescriber {
    override val provider: String = CodeRepositoryPlugin.ID

    override fun describe(evidenceId: UUID): EvidenceDescription? = service.evidence(evidenceId)?.let {
        val failed = it.outcome == Outcome.FAIL
        val guide = RemediationGuide.forCheck(it.check.id).takeIf { failed }
        EvidenceDescription(it.repository, false, it.check.id, failed, guide?.what, guide?.why)
    }
}
