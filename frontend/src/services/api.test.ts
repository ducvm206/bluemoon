import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { api, hasSession, logout, setSession } from './api'
const tokens = { accessToken: 'old', refreshToken: 'first', expiresInSeconds: 10 }
const reply = (code: number, data: unknown) => Response.json({ code, data }, { status: code })
const request = vi.fn<typeof fetch>()
beforeEach(() => {
  vi.stubGlobal('fetch', request)
  setSession(tokens)
})
afterEach(() => {
  vi.unstubAllGlobals()
  request.mockReset()
  setSession(null)
})
describe('HTTP client', () => {
  it('rotates both tokens once for concurrent 401 responses and signs out with the new pair', async () => {
    request.mockImplementation(async (path, init) => {
      const header = new Headers(init?.headers)
      if (String(path).endsWith('/auth/refresh')) {
        expect(header.has('Authorization')).toBe(false)
        expect(JSON.parse(String(init?.body))).toEqual({ refreshToken: 'first' })
        return reply(200, { ...tokens, accessToken: 'new', refreshToken: 'next' })
      }
      if (header.get('Authorization') === 'Bearer old') return reply(401, {})
      expect(header.get('Authorization')).toBe('Bearer new')
      return reply(200, true)
    })
    await expect(Promise.all([api('/a'), api('/b')])).resolves.toEqual([true, true])
    expect(
      request.mock.calls.filter(([path]) => String(path).endsWith('/auth/refresh')),
    ).toHaveLength(1)
    await logout()
    expect(request.mock.lastCall?.[1]?.body).toBe('{"refreshToken":"next"}')
  })
  it('clears a revoked session without retry loops', async () => {
    request.mockImplementation(async () => reply(401, {}))
    await expect(api('/auth/me')).rejects.toMatchObject({ status: 401 })
    expect(request).toHaveBeenCalledTimes(2)
    expect(hasSession()).toBe(false)
  })
  it('keeps validation details and does not retry an invalid request', async () => {
    request.mockResolvedValueOnce(
      reply(400, { message: 'Request validation failed', details: { fullName: 'required' } }),
    )
    await expect(
      api('/residents', { method: 'POST', body: { fullName: '' } }),
    ).rejects.toMatchObject({ details: { fullName: 'required' } })
    expect(request).toHaveBeenCalledTimes(1)
  })
  it('skips auth on public requests and does not try to refresh a rejected login', async () => {
    request.mockResolvedValueOnce(reply(401, {}))
    await expect(api('/auth/login', { method: 'POST', public: true })).rejects.toMatchObject({
      status: 401,
    })
    expect(request).toHaveBeenCalledTimes(1)
    expect(new Headers(request.mock.calls[0][1]?.headers).has('Authorization')).toBe(false)
  })
  it('allows the browser to set multipart boundaries', async () => {
    const form = new FormData()
    request.mockResolvedValueOnce(reply(201, { id: 'file-id' }))
    expect(await api('/attachments', { method: 'POST', body: form })).toEqual({ id: 'file-id' })
    expect(request.mock.calls[0][1]?.body).toBe(form)
    expect(new Headers(request.mock.calls[0][1]?.headers).has('Content-Type')).toBe(false)
  })
})
