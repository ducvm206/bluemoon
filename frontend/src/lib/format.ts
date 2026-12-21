export const date = (s?: string | null) =>
  s ? new Date(s.length === 10 ? s + 'T00:00:00' : s).toLocaleDateString('vi-VN') : '—'
export const initials = (name: string) =>
  name
    .trim()
    .split(/\s+/)
    .slice(-2)
    .map((w) => w[0])
    .join('')
    .toUpperCase()
export const labels: Record<string, string> = {
  ACTIVE: 'Hoạt động',
  INACTIVE: 'Đã ngừng',
  FIXED: 'Cố định',
  PER_UNIT: 'Theo tiêu thụ',
  MANUAL: 'Thủ công',
  DRAFT: 'Bản nháp',
  ISSUED: 'Đã phát hành',
  PARTIALLY_PAID: 'Đã trả một phần',
  OVERDUE: 'Quá hạn',
  PAID: 'Đã trả',
  CANCELLED: 'Đã hủy',
  AWAITING_APPROVAL: 'Chờ duyệt',
  SUCCEEDED: 'Thành công',
  FAILED: 'Thất bại',
  REFUNDED: 'Đã hoàn tiền',
  PENDING: 'Đang chờ',
  LOCKED: 'Đã khóa',
  AVAILABLE: 'Còn trống',
  OCCUPIED: 'Đang ở',
  MAINTENANCE: 'Bảo trì',
  REJECTED: 'Từ chối',
  OWNER: 'Chủ sở hữu',
  TENANT: 'Người thuê',
  FAMILY_MEMBER: 'Thành viên',
  OTHER: 'Khác',
  SUBMITTED: 'Mới gửi',
  IN_PROGRESS: 'Đang xử lý',
  RESOLVED: 'Đã giải quyết',
  LOW: 'Thấp',
  MEDIUM: 'Trung bình',
  HIGH: 'Cao',
  URGENT: 'Khẩn cấp',
}
export const query = (path: string, params: Record<string, string | number | undefined>) => {
  const search = new URLSearchParams()
  for (const [k, v] of Object.entries(params))
    if (v !== undefined && v !== '') search.set(k, String(v))
  return path + (search.size ? (path.includes('?') ? '&' : '?') + search.toString() : '')
}
