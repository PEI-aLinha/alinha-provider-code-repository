import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { describe, expect, it, vi } from 'vitest'
import { PluginHostContext, type PluginHost } from '@alinha/plugin-sdk'
import { PageAi } from './PageAi'

const REPLY = { id: 'c1', messages: [{ role: 'assistant', text: 'Resposta da IA.', sources: [], organizationSources: [], notAnswered: false, heldForReview: false, createdAt: '2026-12-14T10:00:00Z' }] }

function renderAi(can: PluginHost['can']) {
  const api = vi.fn(async (path: string, init?: RequestInit) => {
    if (path === '/assistant/conversations' && init?.method === 'POST') return { id: 'c1', messages: [] }
    if (path === '/assistant/conversations/c1/messages') return REPLY
    return undefined
  })
  const host = { tenantId: 't', organization: null, organizations: [], user: { id: 'u', name: 'Rui', roles: [] }, can, api: api as unknown as PluginHost['api'], reauthenticate: async () => {} } as PluginHost
  render(
    <QueryClientProvider client={new QueryClient()}>
      <PluginHostContext.Provider value={host}>
        <MemoryRouter><PageAi questions={[{ label: 'Primeira com IA', question: 'Pergunta um?' }, { label: 'Segunda com IA', question: 'Pergunta dois?' }]} /></MemoryRouter>
      </PluginHostContext.Provider>
    </QueryClientProvider>,
  )
  return api
}

describe('PageAi', () => {
  it('offers each question and asks only the one clicked, reading nothing before', async () => {
    const api = renderAi(() => true)
    expect(api).not.toHaveBeenCalled()

    fireEvent.click(screen.getByRole('button', { name: 'Segunda com IA' }))

    await waitFor(() => expect(screen.getByText('Resposta da IA.')).toBeTruthy())
    const sent = api.mock.calls.find(([p]) => p === '/assistant/conversations/c1/messages')![1] as RequestInit
    expect(JSON.parse(sent.body as string)).toEqual({ text: 'Pergunta dois?' })
  })

  it('shows nothing to someone who may not use the assistant', () => {
    renderAi((resource) => resource !== 'conversation')

    expect(screen.queryByRole('button', { name: 'Primeira com IA' })).toBeNull()
  })
})
