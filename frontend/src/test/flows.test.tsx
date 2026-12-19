import { describe, it, expect, vi, afterEach } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { Access } from '@/pages/auth/Access'
import { Session } from '@/app/session'
import { Guard } from '@/app/App'
import { setSession } from '@/services/api'
import { query } from '@/lib/format'
import type { ReactNode } from 'react'
const user = {
  id: 'u1',
  email: 'user@example.test',
  role: 'RESIDENT',
  status: 'ACTIVE',
  fullName: 'An',
} as const
function mount(children: ReactNode) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  return render(
    <MemoryRouter>
      <QueryClientProvider client={client}>
        <Session.Provider value={user}>{children}</Session.Provider>
      </QueryClientProvider>
    </MemoryRouter>,
  )
}
afterEach(() => {
  vi.unstubAllGlobals()
  setSession(null)
  sessionStorage.clear()
})
describe('Access', () => {
  it('protects administrative pages even when navigated to directly', () => {
    mount(
      <Guard allow={['ADMIN']}>
        <div>Tài khoản quản trị</div>
      </Guard>,
    )
    expect(screen.getByText('403')).toBeInTheDocument()
    expect(screen.queryByText('Tài khoản quản trị')).toBeNull()
  })
  it('allows the resident to view their pages', () => {
    mount(<Guard allow={['RESIDENT']}>Căn hộ</Guard>)
    expect(screen.getByText('Căn hộ')).toBeVisible()
  })
  it('does not submit invalid registration or allow selecting a role', async () => {
    const fetcher = vi.fn()
    vi.stubGlobal('fetch', fetcher)
    mount(<Access create />)
    await userEvent.click(screen.getByRole('button', { name: 'Tạo tài khoản' }))
    expect(await screen.findByText('Nhập mã mời do ban quản lý cấp.')).toBeVisible()
    expect(screen.queryByRole('combobox')).toBeNull()
    expect(fetcher).not.toHaveBeenCalled()
  })
})
describe('Filters', () => {
  it('omits empty filters while keeping page zero', () =>
    expect(query('/apartments', { page: 0, status: '', size: 10 })).toBe(
      '/apartments?page=0&size=10',
    ))
})
