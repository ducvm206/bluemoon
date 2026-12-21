import type { Tokens, Role } from '@/types'

const base = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081/api/v1').replace(
  /\/$/,
  '',
)
export const isDemo = import.meta.env.DEV && import.meta.env.MODE === 'demo'
const key = 'bluemoon.session.' + (isDemo ? 'preview' : base)
let tokens: Tokens | null = null
try {
  tokens = JSON.parse(sessionStorage.getItem(key) ?? 'null')
} catch {
  sessionStorage.removeItem(key)
}
let generation = 0
let refreshTask: Promise<void> | undefined
export function setSession(value: Tokens | null) {
  generation++
  refreshTask = undefined
  tokens = value
  if (value) sessionStorage.setItem(key, JSON.stringify(value))
  else sessionStorage.removeItem(key)
}
export const hasSession = () => !!tokens?.accessToken
export class ApiError extends Error {
  status: number
  details: Record<string, string>
  constructor(status: number, message: string, details: Record<string, string> = {}) {
    super(message)
    this.status = status
    this.details = details
  }
}
const errorMessages: Record<string, string> = {
  'Stripe Checkout is not configured':
    'Máy chủ chưa cấu hình Stripe. Bạn có thể chọn chuyển khoản thủ công.',
  'Stripe requires a whole number of VND': 'Stripe chỉ nhận số tiền nguyên VND.',
  "Payment exceeds the invoice's remaining balance":
    'Số tiền vượt hạn mức còn lại sau khi trừ cả các giao dịch đang chờ.',
  'Payment proof is already attached to a payment': 'Chứng từ đã gắn với giao dịch khác.',
  'An invoice already exists for this apartment and period': 'Căn hộ đã có hóa đơn trong kỳ này.',
  'A utility reading cannot be changed after invoice generation':
    'Không thể sửa chỉ số sau khi lập hóa đơn.',
  'A utility reading already exists for this period': 'Đã ghi chỉ số cho kỳ này.',
  'The rate date range overlaps an existing rate': 'Khoảng thời gian trùng với đơn giá đã lưu.',
  'Email or password is incorrect': 'Email hoặc mật khẩu chưa đúng, hoặc tài khoản đã bị khóa.',
  'Invitation code is invalid or expired': 'Mã mời không hợp lệ hoặc đã hết hạn.',
  'An account with this email already exists': 'Email này đã có tài khoản.',
  'Current password is incorrect': 'Mật khẩu hiện tại chưa đúng.',
  'Invitation expiration must be in the future': 'Hạn của mã mời phải sau thời điểm hiện tại.',
  'Apartment already has an active primary resident': 'Căn hộ đã có người đại diện.',
  'Resident already has an active apartment link': 'Cư dân đang có liên kết với một căn hộ khác.',
  'Request validation failed': 'Vui lòng kiểm tra các trường đã nhập.',
  'An apartment with this number already exists in the building':
    'Số căn hộ đã tồn tại trong tòa nhà.',
  'The request conflicts with existing data or a data rule':
    'Dữ liệu bị trùng hoặc còn liên kết với bản ghi khác.',
}
type Options = {
  method?: 'POST' | 'PUT' | 'PATCH' | 'DELETE' | 'GET'
  body?: unknown
  public?: boolean
  signal?: AbortSignal
}
async function send<T>(path: string, opts: Options): Promise<T> {
  if (isDemo) {
    const { preview } = await import('@/demo/preview')
    return preview(path, opts.method ?? 'GET', tokens?.accessToken as Role | undefined) as T
  }
  const headers: Record<string, string> = { Accept: 'application/json' }
  if (!opts.public && tokens) headers.Authorization = 'Bearer ' + tokens.accessToken
  const body = opts.body instanceof FormData ? opts.body : JSON.stringify(opts.body)
  if (typeof body === 'string') headers['Content-Type'] = 'application/json'
  let res: Response
  try {
    res = await fetch(base + path, {
      method: opts.method ?? 'GET',
      body,
      headers,
      signal: opts.signal,
    })
  } catch (error) {
    if (opts.signal?.aborted) throw error
    throw new ApiError(0, 'Không thể kết nối máy chủ. Vui lòng kiểm tra kết nối rồi thử lại.')
  }
  const json = await res.json().catch(() => null)
  if (!res.ok || json?.code !== res.status || !('data' in json)) {
    const serverMessage = json?.data?.message
    const missingData = [
      ['No effective rate is configured for fee category ', 'Chưa có đơn giá hiệu lực cho '],
      ['A utility reading is required for fee category ', 'Chưa nhập chỉ số cho '],
      ['Apartment area is required for ', 'Cần nhập diện tích căn hộ để tính '],
    ].find(([prefix]) => typeof serverMessage === 'string' && serverMessage.startsWith(prefix))
    if (missingData) {
      throw new ApiError(res.status, missingData[1] + serverMessage.slice(missingData[0].length))
    }
    const friendly: Record<number, string> = {
      401: 'Phiên đăng nhập không hợp lệ.',
      403: 'Bạn không có quyền thực hiện thao tác này.',
      404: 'Không tìm thấy dữ liệu.',
      409: 'Dữ liệu có xung đột. Hãy kiểm tra và thử lại.',
      413: 'Tệp vượt quá dung lượng cho phép.',
    }
    throw new ApiError(
      res.status,
      errorMessages[serverMessage] ||
        friendly[res.status] ||
        (res.status < 500 && serverMessage) ||
        'Máy chủ chưa phản hồi đúng. Vui lòng thử lại.',
      json?.data?.details,
    )
  }
  return json.data
}
function renew(epoch: number) {
  if (refreshTask) return refreshTask
  refreshTask = send<Tokens>('/auth/refresh', {
    method: 'POST',
    public: true,
    body: { refreshToken: tokens?.refreshToken },
  })
    .then((value) => {
      if (generation !== epoch) throw new ApiError(401, 'Phiên đã thay đổi.')
      tokens = value
      sessionStorage.setItem(key, JSON.stringify(value))
    })
    .catch((error) => {
      if (
        generation === epoch &&
        error instanceof ApiError &&
        [400, 401, 403].includes(error.status)
      )
        expire()
      throw error
    })
    .finally(() => {
      if (generation === epoch) refreshTask = undefined
    })
  return refreshTask
}
function expire() {
  setSession(null)
  window.dispatchEvent(new Event('bluemoon:expired'))
}
export async function api<T>(path: string, opts: Options = {}): Promise<T> {
  const epoch = generation
  const original = tokens
  if (!opts.public && !original) throw new ApiError(401, 'Vui lòng đăng nhập.')
  try {
    return await send<T>(path, opts)
  } catch (error) {
    if (opts.public || !(error instanceof ApiError) || error.status !== 401 || epoch !== generation)
      throw error
    // A different request may have already rotated the tokens while this one was in flight.
    if (original === tokens) await renew(epoch)
    if (epoch !== generation) throw error
    try {
      return await send<T>(
        path,
        path === '/auth/logout' ? { ...opts, body: { refreshToken: tokens?.refreshToken } } : opts,
      )
    } catch (retryError) {
      if (retryError instanceof ApiError && retryError.status === 401 && epoch === generation)
        expire()
      throw retryError
    }
  }
}
export const logout = () =>
  api('/auth/logout', { method: 'POST', body: { refreshToken: tokens?.refreshToken } })
