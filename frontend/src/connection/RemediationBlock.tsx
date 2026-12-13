import type { components } from '@alinha/api-client'

type Remediation = components['schemas']['Remediation']

/** What / why / how to fix a failed check (deterministic text from the backend), collapsed until asked for. */
export function RemediationBlock({ remediation }: { remediation: Remediation }) {
  return (
    <details className="mt-2 rounded-md border border-line-soft p-3 text-[0.8125rem] text-ink-soft">
      <summary className="cursor-pointer font-semibold text-ink">Como corrigir</summary>
      <dl className="mt-2 flex flex-col gap-2">
        <div><dt className="font-semibold text-ink">O que se passa</dt><dd>{remediation.what}</dd></div>
        <div><dt className="font-semibold text-ink">Porque importa</dt><dd>{remediation.why}</dd></div>
        <div><dt className="font-semibold text-ink">O que fazer</dt><dd>{remediation.how}</dd></div>
      </dl>
    </details>
  )
}
