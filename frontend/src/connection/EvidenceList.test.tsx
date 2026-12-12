import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'
import { EvidenceList } from './EvidenceList'
import type { Evidence } from './types'

afterEach(cleanup)

const evidence = (repository: string): Evidence => ({
  id: `${repository}-mfa`, repository, check: 'branch_protection', outcome: 'PASS', strength: 'AUTOMATIC',
  details: {}, remediation: null,
} as unknown as Evidence)

describe('EvidenceList', () => {
  it('shows five repositories per page, with a pager', () => {
    render(<EvidenceList evidence={Array.from({ length: 12 }, (_, i) => evidence(`acme/repo-${i + 1}`))} />)
    expect(screen.getAllByRole('heading', { level: 3 })).toHaveLength(5)
    expect(screen.getByText('1–5 de 12')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Página seguinte' }))
    expect(screen.getByText('acme/repo-6')).toBeTruthy()
  })

  it('has no pager for a few repositories', () => {
    render(<EvidenceList evidence={[evidence('acme/api'), evidence('acme/web')]} />)
    expect(screen.queryByRole('navigation', { name: 'Páginas' })).toBeNull()
  })
})
