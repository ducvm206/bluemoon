import { it, expect, vi, afterEach } from 'vitest'
import { render, screen, fireEvent, cleanup } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { Session } from '@/app/session'
import { setSession } from '@/services/api'
import { Payments } from '@/features/payments/Payments'
import { Invoices } from '@/features/invoices/Invoices'
import { Buildings, Apartments, Residents } from '@/pages/manager/Property'
import { Readings } from '@/pages/manager/Fees'
import { csv, filterReport } from '@/pages/manager/Reports'
import type { ReactNode } from 'react'

afterEach(() => {
  cleanup()
  vi.unstubAllGlobals()
  setSession(null)
})
function mount(view: ReactNode, data: Record<string, unknown>) {
  const posts: string[] = []
  setSession({ accessToken: 'a', refreshToken: 'r', expiresInSeconds: 600 })
  vi.stubGlobal('fetch', async (url: string, opts: RequestInit) => {
    const path = url.split('?')[0].split('/').pop()!
    if (opts.method === 'POST') posts.push(url)
    const result =
      path === 'invoices' && url.includes('apartmentId=')
        ? { items: [], totalElements: 0 }
        : (data[path] ?? { items: [], totalPages: 1 })
    return Response.json({
      code: 200,
      data:
        typeof result === 'function'
          ? result(new URL(url, 'http://localhost').searchParams)
          : result,
    })
  })
  render(
    <MemoryRouter>
      <QueryClientProvider client={new QueryClient()}>
        <Session.Provider
          value={{
            id: 'm',
            role: 'MANAGER',
            status: 'ACTIVE',
            fullName: 'M',
            email: 'm@example.test',
          }}
        >
          {view}
        </Session.Provider>
      </QueryClientProvider>
    </MemoryRouter>,
  )
  return posts
}
it('issues all matching drafts across pages only after confirmation', async () => {
  const items = Array.from({ length: 13 }, (_, n) => ({
    id: String(n),
    apartmentNumber: n === 12 ? 'B201' : 'A' + (101 + n),
    billingPeriod: '2026-01-01',
    dueDate: '2026-01-15',
    totalAmount: 50000,
    paidAmount: 0,
    remainingAmount: 50000,
    status: n === 11 ? 'ISSUED' : 'DRAFT',
  }))
  const posts = mount(<Invoices />, { invoices: { items, totalPages: 1 } })
  fireEvent.change(screen.getByLabelText('Tìm theo mã hộ'), { target: { value: 'a1' } })
  fireEvent.click(await screen.findByText('Duyệt toàn bộ (11)'))
  expect(posts).toHaveLength(0)
  fireEvent.click(screen.getByText('Xác nhận phát hành'))
  expect(await screen.findByText('Thành công 11/11')).toBeVisible()
  expect(posts.map((url) => url.split('/').at(-2))).toEqual(items.slice(0, 11).map((i) => i.id))
})
it('approves only selected manual payments', async () => {
  const items = ['MANUAL', 'STRIPE', 'MANUAL', 'MANUAL'].map((method, i) => ({
    id: 'p' + i,
    method,
    invoiceId: 'i',
    apartmentNumber: 'A101',
    amount: 200000,
    createdAt: '2026-01-01',
    status: 'AWAITING_APPROVAL',
  }))
  const posts = mount(<Payments />, { payments: { items, totalPages: 1 } })
  fireEvent.click(await screen.findByLabelText('Chọn A101 · p0'))
  fireEvent.click(screen.getByLabelText('Chọn A101 · p2'))
  expect(screen.queryByLabelText('Chọn A101 · p1')).toBeNull()
  fireEvent.click(screen.getByText('Duyệt đã chọn (2)'))
  fireEvent.click(screen.getByText('Xác nhận duyệt'))
  await screen.findByText('Thành công 2/2')
  expect(posts.map((url) => url.split('/').slice(-2).join('/'))).toEqual([
    'p0/approve',
    'p2/approve',
  ])
})
it('lists apartments without readings and opens entry for the chosen room', async () => {
  mount(<Readings />, {
    apartments: {
      items: ['A101', 'A102'].map((id) => ({ id, apartmentNumber: id, buildingName: 'A' })),
      totalPages: 1,
    },
    'utility-readings': [],
    'fee-categories': [{ id: 'e', name: 'Điện', active: true, calculationMethod: 'PER_UNIT' }],
  })
  fireEvent.click(await screen.findByText('A102'))
  expect(screen.getByText(/Căn A102/)).toBeVisible()
  fireEvent.click(await screen.findByText('Ghi chỉ số'))
  expect(await screen.findByText('Chỉ số tiện ích')).toBeVisible()
})
it('filters exported CSV including quoted cells', () => {
  expect(csv(filterReport('apartment,note\nA102,"a,b"\nB101,b', ' a10 '))).toEqual([
    ['apartment', 'note'],
    ['A102', 'a,b'],
  ])
})
it('finds buildings by manager without accents and clears search', async () => {
  mount(<Buildings />, {
    buildings: {
      items: [
        { id: 'a', name: 'Tòa A', managerName: 'Đỗ Hải' },
        { id: 'b', name: 'Tòa B' },
      ],
      totalPages: 1,
      page: 0,
    },
  })
  const input = screen.getByRole('searchbox')
  fireEvent.change(input, { target: { value: 'do hai' } })
  await screen.findByText('1 kết quả')
  expect(screen.getByText('Tòa A')).toBeVisible()
  expect(screen.queryByText('Tòa B')).toBeNull()
  fireEvent.change(input, { target: { value: '' } })
  expect(await screen.findByText('Tòa B')).toBeVisible()
})
it('searches all apartment pages within the chosen building', async () => {
  mount(<Apartments />, {
    buildings: { items: [{ id: 'a', name: 'A' }], totalPages: 1 },
    apartments: (q: URLSearchParams) => ({
      items:
        q.get('page') === '1' && q.get('buildingId') === 'a'
          ? [{ id: '1', apartmentNumber: 'A201', status: 'AVAILABLE' }]
          : [],
      totalPages: 2,
      page: 0,
    }),
  })
  await screen.findByRole('option', { name: 'A' })
  fireEvent.change(screen.getByRole('combobox'), { target: { value: 'a' } })
  fireEvent.change(screen.getByRole('searchbox'), { target: { value: 'a201' } })
  expect(await screen.findByText('A201')).toBeVisible()
})
it('matches current residences only', async () => {
  mount(<Residents />, {
    residents: {
      items: [
        {
          id: 'r',
          fullName: 'An',
          apartments: [
            { apartmentNumber: 'A101', endDate: '2025-01-01' },
            { apartmentNumber: 'B102', endDate: null },
          ],
        },
      ],
      totalPages: 1,
      page: 0,
    },
  })
  const input = screen.getByRole('searchbox')
  fireEvent.change(input, { target: { value: 'a101' } })
  expect(await screen.findByText(/Không tìm thấy kết quả/)).toBeVisible()
  fireEvent.change(input, { target: { value: 'b102' } })
  expect(await screen.findByText('An')).toBeVisible()
})
