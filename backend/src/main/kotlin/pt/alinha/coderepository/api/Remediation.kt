package pt.alinha.coderepository.api

/**
 * How to fix a failed check, in plain European Portuguese (what / why / how). Deterministic text, never generated:
 * the same check always gives the same guide. Shown next to a failing check and wherever a consumer shows its evidence.
 */
data class Remediation(val what: String, val why: String, val how: String)

/** The guide of each check of this provider, by check id (`CodeEvidence.check`). */
object RemediationGuide {
    private val GUIDES: Map<String, Remediation> = mapOf(
        "branch_protection" to Remediation(
            what = "O ramo principal do repositório pode ser alterado diretamente, sem passar por revisão.",
            why = "Sem proteção, uma alteração errada ou maliciosa chega à versão em produção sem que ninguém a veja.",
            how = "Nas definições do repositório, ative a proteção do ramo principal: exija pedidos de integração (pull requests) " +
                "e impeça envios diretos e a remoção do ramo.",
        ),
        "required_reviews" to Remediation(
            what = "Os pedidos de integração podem ser aceites sem a aprovação de outra pessoa.",
            why = "Uma segunda pessoa a rever apanha erros e falhas de segurança antes de chegarem ao produto.",
            how = "Na proteção do ramo principal, exija pelo menos uma aprovação antes de integrar e impeça que o autor aprove o próprio pedido.",
        ),
        "dependency_alerts" to Remediation(
            what = "Há bibliotecas usadas pelo código com falhas de segurança conhecidas, ou o aviso automático está desligado.",
            why = "Quem ataca procura primeiro as falhas já publicadas em bibliotecas desatualizadas.",
            how = "Ative os alertas de dependências nas definições de segurança do repositório e atualize as bibliotecas " +
                "apontadas, começando pelas de gravidade crítica e alta.",
        ),
        "secret_scanning" to Remediation(
            what = "Foram encontradas palavras-passe ou chaves de acesso guardadas no código, ou a deteção está desligada.",
            why = "Quem vir o código pode usar essas credenciais para entrar nos sistemas da organização.",
            how = "Ative a deteção de segredos nas definições de segurança. Para cada segredo encontrado, troque-o por um novo " +
                "(o antigo deve ser considerado exposto) e guarde-o fora do código.",
        ),
    )

    fun forCheck(check: String): Remediation? = GUIDES[check]
}
