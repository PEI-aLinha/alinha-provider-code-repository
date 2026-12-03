import { definePlugin } from '@alinha/plugin-sdk'
import { GitBranch } from 'lucide-react'
import { RESOURCE } from './connection/types'
import { CodeRepositoryPage } from './pages/CodeRepositoryPage'

/**
 * The plugin's frontend entry point. The shell reads this object and mounts
 * the routes and the menu — nothing to register by hand in the shell.
 *   area 'client'     → /org/:org/<path>
 *   area 'consultant' → /portfolio/:org/<path>
 * User-visible text (title, label) is in European Portuguese, plain language
 * (UI requirement in the technical report). Paths are in English.
 *
 * The page and its entry need `code-repository:read`, like the API behind them: a role without it gets the shell's
 * "no access" page instead of a 403 from the API (alinha#209).
 */
export default definePlugin({
  id: 'code-repository',
  name: 'Code Repository',
  routes: {
    client: [
      { path: 'integrations/code-repository', handle: { title: 'Repositório de código', resource: RESOURCE }, Component: CodeRepositoryPage },
    ],
  },
  nav: [
    { label: 'Repositório de código', path: 'integrations/code-repository', area: 'client', icon: GitBranch, resource: RESOURCE, order: 70 },
  ],
})
