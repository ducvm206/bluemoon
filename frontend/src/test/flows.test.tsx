import { describe, it, expect, vi, afterEach } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { Access } from '@/pages/auth/Access'
import { Session } from '@/app/session'
import { Guard } from '@/app/App'
import { PaymentDetail } from '@/features/payments/Payments'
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
describe('Stripe return', () => {
  function checkout(owner: string, invoiceId = 'inv') {
    setSession({ accessToken: 'a', refreshToken: 'r', expiresInSeconds: 600 })
    sessionStorage.setItem('checkout', JSON.stringify({ user: owner, invoice: 'inv', id: 'pay' }))
    const request = vi.fn(async () =>
      Response.json({
        code: 200,
        data: {
          id: 'pay',
          invoiceId,
          method: 'STRIPE',
          status: 'PENDING',
          amount: 300000,
        },
      }),
    )
    vi.stubGlobal('fetch', request)
    mount(<PaymentDetail callback />)
    return request
  }
  it('does not query a different account’s payment', () => {
    const request = checkout('other')
    expect(screen.getByText(/Không tìm thấy phiên/)).toBeVisible()
    expect(request).not.toHaveBeenCalled()
  })
  it('hides a mismatched invoice', async () => {
    checkout(user.id, 'different')
    expect(await screen.findByText(/không khớp phiên/)).toBeVisible()
    expect(screen.queryByText('Đang chờ')).toBeNull()
  })
  it('reads status without creating or confirming a transaction', async () => {
    const request = checkout(user.id)
    expect(await screen.findByText('Đang chờ')).toBeVisible()
    expect(request).toHaveBeenCalledExactlyOnceWith(
      expect.stringMatching(/payments\/pay$/),
      expect.objectContaining({ method: 'GET' }),
    )
    expect(screen.queryByText('Thành công')).toBeNull()
  })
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
