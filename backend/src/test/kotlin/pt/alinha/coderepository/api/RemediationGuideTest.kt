package pt.alinha.coderepository.api

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import pt.alinha.coderepository.internal.domain.CodeCheck

class RemediationGuideTest {
    @Test
    fun `every check that can fail has what, why and how in plain text`() {
        CodeCheck.entries.forEach { check ->
            val guide = RemediationGuide.forCheck(check.id)
            assertThat(guide).describedAs(check.id).isNotNull()
            assertThat(guide!!.what).isNotBlank()
            assertThat(guide.why).isNotBlank()
            assertThat(guide.how).isNotBlank()
        }
    }

    @Test
    fun `an unknown check has no guide`() {
        assertThat(RemediationGuide.forCheck("signed_commits")).isNull()
    }
}
