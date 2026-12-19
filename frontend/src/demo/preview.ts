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
const lists: Record<string, Record<string, unknown>[]> = {
  '/admin/users': people,
  '/buildings': [building],
  '/apartments': rooms,
  '/residents': [profile],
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
  if (!lists[url]) throw new ApiError(404, 'Không có dữ liệu mẫu cho trang này.')
  const rows = (
    url === '/apartments' && role === 'RESIDENT' ? rooms.slice(0, 1) : lists[url]
  ).filter((record: Record<string, unknown>) =>
    ['status', 'apartmentId', 'entityId', 'entityType', 'userId'].every(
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
