package pt.alinha.coderepository.internal

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.context.ApplicationEventPublisher
import org.springframework.transaction.support.TransactionOperations
import pt.alinha.coderepository.internal.domain.CodeCheck
import pt.alinha.core.compliance.CatalogueRegistry
import java.nio.file.Path
import kotlin.io.path.exists

class ControlMappingTest {
    private val registry = CatalogueRegistry(
        repoRoot().resolve("frameworks").toString(),
        ApplicationEventPublisher { },
        TransactionOperations.withoutTransaction(),
    ).apply { onStartup() }
    private val catalogue = registry.get("nis2-qnrcs", 1)!!

    @Test
    fun `every check maps to at least one control`() {
        CodeCheck.entries.forEach { assertThat(ControlMapping.controlsFor(it)).describedAs(it.id).isNotEmpty() }
    }

    @Test
    fun `every mapped control exists in NIS2 QNRCS v1 and is technical`() {
        val controls = catalogue.controls.associateBy { it.id }
        ControlMapping.CONTROLS.values.flatten().toSet().forEach { id ->
            assertThat(controls).describedAs("control $id").containsKey(id)
            assertThat(controls.getValue(id).technical).describedAs("control $id is technical").isTrue()
        }
    }


    @Test
    fun `the provider mapping is exactly the evidence map, the single source (alinha#29)`() {
        val map = registry.evidenceMap("nis2-qnrcs", 1)!!
        val fromMap = map.providers.single { it.provider == "code-repository" }.checks.associate { it.check to it.controls.toSet() }
        val fromCode = ControlMapping.CONTROLS.filterValues { it.isNotEmpty() }.mapKeys { it.key.id }

        assertThat(fromCode).isEqualTo(fromMap)
        assertThat(ControlMapping.VERSION).isEqualTo(map.mappingVersion)
    }

    private fun repoRoot(): Path =
        generateSequence(Path.of("").toAbsolutePath()) { it.parent }.first { it.resolve("settings.gradle.kts").exists() }
}
