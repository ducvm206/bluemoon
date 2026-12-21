import { LayoutDashboard, Tags, Gauge, Receipt, Wallet, ChartColumn, Landmark } from 'lucide-react'
import { Dashboard } from '@/pages/Dashboard'
import { Fees, Readings } from '@/pages/manager/Fees'
import { Reports } from '@/pages/manager/Reports'
import { Invoices, Generate, Detail } from '@/features/invoices/Invoices'
import { Payments, PaymentDetail, Pay } from '@/features/payments/Payments'
import { useEffect, useState, lazy, Suspense, type ReactNode } from 'react'
import {
  Link,
  NavLink,
  Navigate,
  Outlet,
  Route,
  Routes,
  useLocation,
  useNavigate,
} from 'react-router-dom'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import {
  Users,
  KeyRound,
  LogOut,
  Menu,
  Building2,
  DoorOpen,
  Bell,
  Home,
  Settings,
  History,
  Wrench,
  X,
} from 'lucide-react'
import { ApiError, api, hasSession, logout, setSession, isDemo } from '@/services/api'
import { roles, type Role, type CurrentUser } from '@/types'
import { initials } from '@/lib/format'
import { Brand, Button, Loading, ErrorText } from '@/components/ui'
import { landingPath, Session, useUser } from './session'
import { Account } from '@/pages/auth/Account'
import { Users as UserList, UserDetail } from '@/pages/admin/Users'
import { Audit, Notices, Maintenance } from '@/pages/Support'
import { Buildings, Apartments, Residents, MyApartment } from '@/pages/manager/Property'

const Access = lazy(() => import('@/pages/auth/Access').then((m) => ({ default: m.Access })))
const common = [['Thông báo', '/notifications', Bell]] as const
const management = [
  ['Tổng quan', '/manage/dashboard', LayoutDashboard],
  ['Tòa nhà', '/manage/buildings', Building2],
  ['Căn hộ', '/manage/apartments', DoorOpen],
  ['Cư dân', '/manage/residents', Users],
  ['Loại phí', '/manage/fees', Tags],
  ['Chỉ số điện nước', '/manage/readings', Gauge],
  ['Hóa đơn', '/manage/invoices', Receipt],
  ['Thanh toán', '/manage/payments', Wallet],
  ['Công nợ', '/manage/debts', Landmark],
  ['Báo cáo', '/manage/reports', ChartColumn],
  ['Sửa chữa', '/manage/maintenance', Wrench],
  ...common,
  ['Nhật ký', '/manage/audit-logs', History],
] as const
const resident = [
  ['Tổng quan', '/me/dashboard', LayoutDashboard],
  ['Hóa đơn', '/me/invoices', Receipt],
  ['Thanh toán', '/me/payments', Wallet],
  ['Căn hộ của tôi', '/me/apartment', Home],
  ['Sửa chữa', '/me/maintenance', Wrench],
  ...common,
] as const
function Layout({ leave }: { leave: () => void }) {
  const user = useUser()
  const [expanded, set] = useState(false)
  const [leaving, busy] = useState(false)
  const links =
    user.role === 'RESIDENT'
      ? resident
      : user.role === 'ADMIN'
        ? [...management, ['Tài khoản', '/admin/users', KeyRound] as const]
        : management
  const groups: Record<string, string> = {
    '/manage/fees': 'Tài chính',
    '/manage/buildings': 'Quản lý',
    '/manage/maintenance': 'Vận hành',
  }
  const profile = user.role === 'RESIDENT' ? '/me/profile' : '/account'
  const { pathname } = useLocation()
  useEffect(() => {
    set(false)
    window.scrollTo(0, 0)
  }, [pathname])
  return (
    <div className="shell">
      {expanded && (
        <button
          aria-label="Đóng thanh điều hướng"
          className="fixed inset-0 z-20 bg-slate-900/40 lg:hidden"
          onClick={() => set(false)}
        />
      )}
      <aside className={'sidebar ' + (expanded ? 'expanded' : '')}>
        <div className="flex items-center justify-between px-3 pb-6 text-primary">
          <Brand />
          <button className="lg:hidden" onClick={() => set(false)} aria-label="Đóng">
            <X />
          </button>
        </div>
        <nav className="space-y-1">
          {links.map(([name, to, Icon]) => (
            <div key={to}>
              {groups[to] && <p className="nav-group">{groups[to]}</p>}
              <NavLink to={to}>
                <Icon />
                {name}
              </NavLink>
            </div>
          ))}
        </nav>
        <div className="mt-auto pt-5 border-t border-line">
          <NavLink to={profile}>
            <Settings />
            Tài khoản của tôi
          </NavLink>
          <button
            disabled={leaving}
            onClick={async () => {
              busy(true)
              try {
                await logout()
              } catch {
                /* Always remove the local session. */
              } finally {
                leave()
              }
            }}
          >
            <LogOut />
            Đăng xuất
          </button>
        </div>
      </aside>
      <div className="lg:pl-[246px]">
        <header className="h-[68px] flex bg-white items-center border-b border-line px-5 md:px-9 gap-4">
          <button className="lg:hidden" aria-label="Menu" onClick={() => set(true)}>
            <Menu />
          </button>
          <span className="font-bold text-muted hidden sm:block">
            {links.find(([, path]) => pathname.startsWith(path))?.[0] || 'Tài khoản của tôi'}
          </span>
          {isDemo && (
            <span className="ml-auto rounded-full bg-blue-50 px-3 py-1 text-xs text-blue-800 font-bold">
              Dữ liệu mẫu · Chỉ xem
            </span>
          )}
          <Link
            to="/notifications"
            aria-label="Thông báo"
            className={isDemo ? 'p-2 text-muted' : 'ml-auto p-2 text-muted'}
          >
            <Bell size={20} />
          </Link>
          <Link
            to={profile}
            className="flex items-center gap-3 sm:border-l border-line sm:pl-5"
            aria-label="Hồ sơ"
          >
            <span className="avatar">{initials(user.fullName)}</span>
            <div className="hidden sm:block">
              <b className="text-sm line-clamp-1">{user.fullName}</b>
              <div className="text-xs text-muted">{roles[user.role]}</div>
            </div>
          </Link>
        </header>

        <main className="max-w-[1480px] mx-auto p-4 md:px-9 md:py-7 space-y-5">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
function ErrorPage({ code }: { code: number }) {
  const user = useUser()
  return (
    <section className="panel p-12 text-center space-y-4">
      <h1 className="text-4xl font-extrabold">{code}</h1>
      <p>
        {code === 403
          ? 'Bạn không có quyền truy cập trang này.'
          : 'Không tìm thấy trang bạn yêu cầu.'}
      </p>
      <Button asChild>
        <Link to={landingPath(user.role)}>Về trang chính</Link>
      </Button>
    </section>
  )
}
export function Guard({ allow, children }: { allow: Role[]; children?: ReactNode }) {
  const user = useUser()
  return allow.includes(user.role) ? (children ?? <Outlet />) : <ErrorPage code={403} />
}
function Protected() {
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const cache = useQueryClient()
  const clear = (message?: string) => {
    setSession(null)
    cache.clear()
    navigate('/login', { replace: true, state: { message } })
  }
  const me = useQuery({
    queryKey: ['session'],
    queryFn: ({ signal }) => api<CurrentUser>('/auth/me', { signal }),
    enabled: hasSession(),
  })
  if (!hasSession() || (me.error instanceof ApiError && me.error.status === 401))
    return <Navigate to="/login" replace state={{ from: pathname }} />
  if (me.error || (me.data && me.data.status !== 'ACTIVE'))
    return (
      <div className="p-10 space-y-4">
        <ErrorText error={me.error || 'Tài khoản đã bị khóa.'} />
        <Button onClick={() => clear()}>Trở về đăng nhập</Button>
      </div>
    )
  if (!me.data) return <Loading />
  const account = <Account signOut={() => clear('Đã đổi mật khẩu. Hãy đăng nhập lại.')} />
  return (
    <Session.Provider value={me.data}>
      <Routes>
        <Route element={<Layout leave={() => clear()} />}>
          <Route index element={<Navigate to={landingPath(me.data.role)} replace />} />
          <Route path="account" element={account} />
          <Route path="notifications" element={<Notices />} />
          <Route element={<Guard allow={['ADMIN']} />}>
            <Route path="admin/users" element={<UserList />} />
            <Route path="admin/users/:id" element={<UserDetail />} />
          </Route>
          <Route element={<Guard allow={['MANAGER', 'ADMIN']} />}>
            <Route path="manage/dashboard" element={<Dashboard />} />
            <Route path="manage/fees" element={<Fees />} />
            <Route path="manage/readings" element={<Readings />} />
            <Route path="manage/reports" element={<Reports />} />
            <Route path="manage/debts" element={<Invoices key="debts" debts />} />
            <Route path="manage/invoices" element={<Invoices />} />
            <Route path="manage/invoices/new" element={<Generate />} />
            <Route path="manage/invoices/:id" element={<Detail />} />
            <Route path="manage/payments" element={<Payments />} />
            <Route path="manage/payments/:id" element={<PaymentDetail />} />
            <Route path="manage/audit-logs" element={<Audit />} />
            <Route path="manage/maintenance" element={<Maintenance />} />

            <Route path="manage/buildings" element={<Buildings />} />
            <Route path="manage/apartments" element={<Apartments />} />
            <Route path="manage/residents" element={<Residents />} />
          </Route>
          <Route element={<Guard allow={['RESIDENT']} />}>
            <Route path="me/dashboard" element={<Dashboard />} />
            <Route path="me/invoices" element={<Invoices />} />
            <Route path="me/invoices/:id" element={<Detail />} />
            <Route path="me/invoices/:id/pay" element={<Pay />} />
            <Route path="me/payments" element={<Payments />} />
            <Route path="me/payments/:id" element={<PaymentDetail />} />
            <Route path="payments/success" element={<PaymentDetail callback />} />
            <Route path="payments/cancel" element={<PaymentDetail callback />} />
            <Route path="me/profile" element={account} />
            <Route path="me/maintenance" element={<Maintenance />} />

            <Route path="me/apartment" element={<MyApartment />} />
          </Route>
          <Route path="*" element={<ErrorPage code={404} />} />
        </Route>
      </Routes>
    </Session.Provider>
  )
}
export function App() {
  const cache = useQueryClient(),
    navigate = useNavigate()
  useEffect(() => {
    const expired = () => {
      cache.clear()
      navigate('/login', {
        replace: true,
        state: { message: 'Phiên đăng nhập đã hết hạn.', from: window.location.pathname },
      })
    }
    window.addEventListener('bluemoon:expired', expired)
    return () => window.removeEventListener('bluemoon:expired', expired)
  }, [cache, navigate])
  return (
    <Suspense fallback={<Loading />}>
      <Routes>
        <Route
          path="login"
          element={hasSession() ? <Navigate to="/" replace /> : <Access key="login" />}
        />
        <Route
          path="register"
          element={hasSession() ? <Navigate to="/" replace /> : <Access key="register" create />}
        />
        <Route path="*" element={<Protected />} />
      </Routes>
    </Suspense>
  )
}
