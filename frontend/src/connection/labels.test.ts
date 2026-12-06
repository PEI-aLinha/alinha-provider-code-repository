import { describe, expect, it } from 'vitest'
import { errorText } from './labels'

const GENERIC = 'Algo correu mal na recolha. Tente de novo; se continuar, contacte o suporte.'

describe('errorText', () => {
  it('explains every failure code the collector and the job consumer send', () => {
    const codes = [
      'invalid_credentials', 'installation_not_found', 'provider_not_configured', 'host_not_allowed', 'host_not_found',
      'connection_not_found', 'no_access', 'no_repositories', 'invalid_scope', 'unsupported_host', 'invalid_result',
      'transient_error', 'publish_failed', 'response_too_large', 'secrets_unavailable', 'invalid_connection_ref',
      'unknown_provider',
    ]
    for (const code of codes) expect(errorText(code), code).not.toBe(GENERIC)
  })

  it('does not blame the person for a fault on the platform side', () => {
    for (const code of ['secrets_unavailable', 'invalid_connection_ref', 'unknown_provider']) {
      expect(errorText(code)).toBe('A recolha não está disponível neste momento. Tente mais tarde; se continuar, contacte o suporte.')
    }
  })

  it('talks about the GitHub app, not a token, for a connection made with the app', () => {
    expect(errorText('invalid_credentials', 'app')).not.toMatch(/token/i)
    expect(errorText('no_repositories', 'app')).not.toMatch(/token/i)
    expect(errorText('no_access', 'app')).not.toMatch(/token/i)
    expect(errorText('invalid_credentials', 'token')).toMatch(/token/)
  })

  it('falls back to a generic message for an unknown or missing code', () => {
    expect(errorText('collector_error')).toBe(GENERIC)
    expect(errorText(null)).toBe(GENERIC)
  })
})
