import { definePlugin } from '@alinha/plugin-sdk'
import { GitBranch } from 'lucide-react'
import { RESOURCE } from './connection/types'
import { CodeRepositoryPage } from './pages/CodeRepositoryPage'

const PATH = 'integrations/code-repository'
const TITLE = 'Repositório de código'

/**
 * The plugin's frontend entry point. The shell reads this object and mounts the routes and the menu.
 *   area 'client'     → /org/:org/integrations/code-repository (the organization connects its repository)
 *   area 'consultant' → /portfolio/:org/integrations/code-repository (the consultant follows the checks)
 * An `integrations/<id>` path is listed on the shell's «Integrações» page, not in the side menu.
 * User-visible text is in European Portuguese, plain language; paths are in English.
 *
 * The pages and entries need `code-repository:read`, like the API behind them: a role without it gets the shell's
 * "sem acesso" page instead of a 403 from the API (alinha#209).
 */
export default definePlugin({
  id: 'code-repository',
  name: 'Code Repository',
  routes: {
    client: [{ path: PATH, handle: { title: TITLE, resource: RESOURCE }, Component: CodeRepositoryPage }],
    consultant: [{ path: PATH, handle: { title: TITLE, resource: RESOURCE }, Component: CodeRepositoryPage }],
  },
  nav: [
    { label: TITLE, path: PATH, area: 'client', icon: GitBranch, resource: RESOURCE, order: 70 },
    { label: TITLE, path: PATH, area: 'consultant', icon: GitBranch, resource: RESOURCE, order: 70 },
  ],
})
