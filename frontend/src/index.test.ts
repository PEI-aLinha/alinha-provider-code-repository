import { describe, expect, it } from 'vitest'
import plugin from './index'

describe('code-repository plugin definition (#13)', () => {
  it('has the page in the client and the consultant areas', () => {
    expect(plugin.routes.client?.map((r) => r.path)).toEqual(['integrations/code-repository'])
    expect(plugin.routes.consultant?.map((r) => r.path)).toEqual(['integrations/code-repository'])
    expect(plugin.nav?.map((n) => n.area)).toEqual(['client', 'consultant'])
  })

  it('guards every route and entry with its resource, so a role without it gets the "sem acesso" page', () => {
    const routes = [...(plugin.routes.client ?? []), ...(plugin.routes.consultant ?? [])]
    for (const route of routes) expect(route.handle?.resource).toBe('code-repository')
    for (const entry of plugin.nav ?? []) expect(entry.resource).toBe('code-repository')
  })
})
