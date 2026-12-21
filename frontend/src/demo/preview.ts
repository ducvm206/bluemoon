import type { Role } from '@/types'
import { ApiError } from '@/services/api'

const now = new Date().toISOString()
const people = [
  { id: 'a', fullName: 'Nguyễn Bình An', role: 'ADMIN', email: 'admin@example.test' },
  { id: 'm', fullName: 'Lê Minh Hà', role: 'MANAGER', email: 'manager@example.test' },
  { id: 'r', fullName: 'Trần Phương Anh', role: 'RESIDENT', email: 'resident@example.test' },
].map((p) => ({ ...p, status: 'ACTIVE', lastLoginAt: now, createdAt: now }))
const building = {
  id: 'b',
  name: 'Blue Moon Riverside',
  address: 'Hà Nội',
  managerId: 'm',
  managerName: people[1].fullName,
}
const rooms = Array.from({ length: 16 }, (_, n) => ({
  id: 'u' + n,
  buildingName: building.name,
  buildingId: 'b',
  apartmentNumber: 'A' + (101 + n),
  floorNumber: 1,
  areaSqm: 60,
  status: n < 12 ? 'OCCUPIED' : 'AVAILABLE',
}))
const profile = {
  id: 'p',
  userId: 'r',
  fullName: people[2].fullName,
  email: people[2].email,
  apartments: [
    {
      apartmentId: 'u0',
      apartmentNumber: 'A101',
      buildingId: 'b',
      relationship: 'OWNER',
      primary: true,
      startDate: '2025-01-01',
      endDate: null,
    },
  ],
}
const notices = [
  {
    id: 'n',
    title: 'Lịch bảo trì thang máy',
    message: 'Thang máy số 2 được bảo trì từ 9 giờ đến 11 giờ sáng thứ Bảy.',
    read: false,
    createdAt: now,
  },
]
const month = now.slice(0, 7) + '-01'
const fees = ['Quản lý', 'Phí cố định', 'Điện'].map((name, n) => ({
  id: 'f' + n,
  name,
  unit: ['m²', 'căn', 'kWh'][n],
  calculationMethod: n === 2 ? 'PER_UNIT' : 'FIXED',
  active: true,
}))
const items = fees.map((f, n) => {
  const quantity = [60, 1, 50][n],
    unitPrice = [5000, 50000, 3000][n]
  return { id: f.id, description: f.name, quantity, unitPrice, amount: quantity * unitPrice }
})
const invoice = {
  id: 'inv',
  buildingId: 'b',
  apartmentId: 'u0',
  apartmentNumber: 'A101',
  billingPeriod: month,
  issueDate: month,
  dueDate: month.slice(0, 8) + '28',
  subtotal: 500000,
  discountAmount: 0,
  totalAmount: 500000,
  paidAmount: 200000,
  remainingAmount: 300000,
  status: 'PARTIALLY_PAID',
  items,
}
const payment = {
  apartmentNumber: 'A101',
  id: 'pay',
  invoiceId: 'inv',
  amount: 200000,
  method: 'MANUAL',
  status: 'SUCCEEDED',
  createdAt: now,
  paidAt: now,
}
const lists: Record<string, Record<string, unknown>[]> = {
  '/admin/users': people,
  '/buildings': [building],
  '/apartments': rooms,
  '/residents': [profile],
  '/invoices': [invoice],
  '/debts': [invoice],
  '/payments': [payment],
  '/payments/my-history': [payment],
  '/notifications': notices,
  '/maintenance-requests': [
    {
      id: 't',
      title: 'Thay đèn hành lang',
      apartmentId: 'u0',
      description: 'Đèn trước cửa căn A101 không sáng.',
      priority: 'MEDIUM',
      status: 'RESOLVED',
      resolutionNotes: 'Đã thay bóng đèn.',
      submittedAt: now,
    },
  ],
  '/audit-logs': [
    {
      id: 1,
      userId: 'a',
      entityType: 'USER',
      entityId: 'm',
      action: 'CREATE_USER',
      createdAt: now,
    },
  ],
}
export function preview(path: string, method: string, role?: Role): unknown {
  if (path === '/auth/logout') return { successful: true }
  if (method !== 'GET') throw new ApiError(400, 'Chế độ xem thử chỉ cho phép đọc dữ liệu mẫu.')
  const [url, suffix] = path.split('?')
  const q = new URLSearchParams(suffix)
  const who = people.find((u) => u.role === role)
  if (!who) throw new ApiError(401, 'Vui lòng chọn vai trò.')
  if (url === '/auth/me') return who
  if (url.startsWith('/admin/users/')) return people.find((u) => u.id === url.split('/').pop())
  if (url === '/residents/me') return profile

  if (url === '/dashboard/manager')
    return {
      apartmentCount: rooms.length,
      occupiedApartmentCount: rooms.filter((r) => r.status === 'OCCUPIED').length,
      residentCount: 1,
      monthlyRevenue: 200000,
      totalOutstanding: 300000,
      unpaidInvoiceCount: 1,
      monthlyCollectionRate: 40,
    }
  if (url === '/dashboard/resident')
    return {
      apartments: rooms.slice(0, 1),
      currentInvoices: [invoice],
      totalDue: 300000,
      unreadNotificationCount: notices.filter((n) => !n.read).length,
    }
  if (url === '/fee-categories') return fees
  if (url === '/fee-rates')
    return items
      .filter((i) => i.id === q.get('feeCategoryId'))
      .map((i) => ({ ...i, effectiveFrom: month, effectiveTo: month.slice(0, 8) + '28' }))
  if (url === '/utility-readings')
    return q.get('apartmentId') === 'u0' && q.get('billingPeriod') === month
      ? [
          {
            id: 'read',
            feeCategoryId: 'f2',
            previousReading: 100,
            currentReading: 150,
            consumption: 50,
            recordedAt: now,
          },
        ]
      : []
  if (url === '/invoices/inv') return invoice
  if (url === '/payments/pay') return payment
  const match = !q.get('apartmentId') || q.get('apartmentId') === 'u0'
  if (url === '/debts/summary')
    return { outstandingInvoiceCount: match ? 1 : 0, totalOutstanding: match ? 300000 : 0 }
  if (url.startsWith('/reports/')) {
    const [heads, row, day] = url.endsWith('revenue')
      ? [
          'payment_id,invoice_id,building_id,apartment,paid_at,amount,currency',
          'pay,inv,b,A101,' + now + ',200000,VND',
          now.slice(0, 10),
        ]
      : url.endsWith('debts')
        ? [
            'invoice_id,apartment,remaining_amount,due_date',
            'inv,A101,300000,' + invoice.dueDate,
            invoice.dueDate,
          ]
        : [
            'invoice_id,apartment,total_amount,paid_amount,remaining_amount,status',
            'inv,A101,500000,200000,300000,PARTIALLY_PAID',
            month,
          ]
    return {
      fileName: url.split('/')[2] + '.csv',
      contentType: 'text/csv',
      content:
        heads +
        ((q.get('from') || '') <= day && day <= (q.get('to') || q.get('asOfDate') || '')
          ? '\n' + row
          : ''),
    }
  }
  if (!lists[url]) throw new ApiError(404, 'Không có dữ liệu mẫu cho trang này.')
  const rows = (
    url === '/apartments' && role === 'RESIDENT' ? rooms.slice(0, 1) : lists[url]
  ).filter(
    (record: Record<string, unknown>) =>
      (!q.get('fromPeriod') || month >= q.get('fromPeriod')!) &&
      (!q.get('toPeriod') || month <= q.get('toPeriod')!) &&
      ['invoiceId', 'status', 'apartmentId', 'entityId', 'entityType', 'userId'].every(
        (k) => !q.get(k) || record[k] === q.get(k),
      ),
  )
  const page = Number(q.get('page')),
    size = Number(q.get('size') || 20)
  return {
    items: rows.slice(page * size, (page + 1) * size),
    page,
    size,
    totalPages: Math.ceil(rows.length / size),
    totalElements: rows.length,
  }
}
