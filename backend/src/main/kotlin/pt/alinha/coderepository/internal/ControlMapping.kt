package pt.alinha.coderepository.internal

import org.springframework.stereotype.Component
import pt.alinha.coderepository.CodeRepositoryPlugin
import pt.alinha.coderepository.internal.domain.CodeCheck
import pt.alinha.core.compliance.CatalogueRegistry

/**
 * Which catalogue controls each check is technical evidence for. The mapping is data, not code: it is read from the
 * evidence maps (`frameworks/<framework>/evidence-v<n>.yaml`, alinha#29) of every offered framework version, so one
 * result reaches the NIS2/QNRCS assessment and the essential-practices one alike. Deterministic and versioned (RNF05):
 * every stored evidence row keeps the [version] it was mapped with, the sum of the maps' `mappingVersion`.
 * The PASS/FAIL thresholds live in the worker (README, "Where PASS and FAIL are decided"): changing one there means
 * raising the `mappingVersion` of the maps.
 */
@Component("codeRepositoryControlMapping")
class ControlMapping(private val catalogues: CatalogueRegistry) {
    /** The mapping version to store with this run's evidence. */
    fun version(): Int = catalogues.evidenceMappingVersion()

    fun controlsFor(check: CodeCheck): Set<String> = catalogues.evidenceControlsFor(CodeRepositoryPlugin.ID, check.id)
}
