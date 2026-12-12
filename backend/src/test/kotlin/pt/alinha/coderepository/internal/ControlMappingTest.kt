package pt.alinha.coderepository.internal

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.context.ApplicationEventPublisher
import org.springframework.transaction.support.TransactionOperations
import pt.alinha.coderepository.CodeRepositoryPlugin
import pt.alinha.coderepository.internal.domain.CodeCheck
import pt.alinha.core.compliance.CatalogueRegistry
import java.nio.file.Path
import kotlin.io.path.exists

/** The production path: the real catalogues and evidence maps of the repository, read through [ControlMapping]. */
class ControlMappingTest {
    private val registry = CatalogueRegistry(
        repoRoot().resolve("frameworks").toString(),
        ApplicationEventPublisher { },
        TransactionOperations.withoutTransaction(),
    ).apply { onStartup() }
    private val mapping = ControlMapping(registry)

    @Test
    fun `every check maps to at least one control`() {
        CodeCheck.entries.forEach { assertThat(mapping.controlsFor(it)).describedAs(it.id).isNotEmpty() }
    }

    @Test
    fun `the controls of a check are the union of every offered framework's map`() {
        assertThat(mapping.controlsFor(CodeCheck.BRANCH_PROTECTION)).containsExactlyInAnyOrder("PR.SP-4-S", "ID.GA-9-E", "EP.DEV-4")
        assertThat(mapping.controlsFor(CodeCheck.SECRET_SCANNING)).containsExactlyInAnyOrder("PR.SP-4-S", "PR.SP-4-E", "EP.DEV-4")
    }

    @Test
    fun `dependency alerts are evidence for updated software in essential practices`() {
        assertThat(mapping.controlsFor(CodeCheck.DEPENDENCY_ALERTS))
            .containsExactlyInAnyOrder("ID.AR-1-B", "ID.AR-7-B", "ID.AR-7-E", "EP.DEV-1")
    }

    @Test
    fun `every mapped control exists in its catalogue and is technical`() {
        registry.all().forEach { catalogue ->
            val map = registry.evidenceMap(catalogue.framework, catalogue.version) ?: return@forEach
            val controls = catalogue.controls.associateBy { it.id }
            map.providers.filter { it.provider == CodeRepositoryPlugin.ID }.flatMap { it.checks }.flatMap { it.controls }
                .forEach { id ->
                    assertThat(controls).describedAs("control $id in ${catalogue.framework}").containsKey(id)
                    assertThat(controls.getValue(id).technical).describedAs("control $id is technical").isTrue()
                }
        }
    }

    @Test
    fun `every check the maps list is a check of this provider`() {
        val known = CodeCheck.entries.map { it.id }.toSet()
        registry.all().mapNotNull { registry.evidenceMap(it.framework, it.version) }.forEach { map ->
            val listed = map.providers.filter { it.provider == CodeRepositoryPlugin.ID }.flatMap { it.checks }.map { it.check }.toSet()
            assertThat(known).containsAll(listed)
        }
        val nis2 = registry.evidenceMap("nis2-qnrcs", 1)!!.providers.single { it.provider == CodeRepositoryPlugin.ID }
        assertThat(nis2.checks.map { it.check }).containsExactlyInAnyOrderElementsOf(known)
    }

    @Test
    fun `the mapping version is the sum of the offered maps' versions`() {
        val expected = registry.all().sumOf { registry.evidenceMap(it.framework, it.version)?.mappingVersion ?: 0 }

        assertThat(mapping.version()).isEqualTo(expected).isGreaterThan(2)
    }

    private fun repoRoot(): Path =
        generateSequence(Path.of("").toAbsolutePath()) { it.parent }.first { it.resolve("settings.gradle.kts").exists() }
}
