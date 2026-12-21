import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Link, useNavigate, useLocation } from 'react-router-dom'
import {
  ArrowRight,
  ShieldCheck,
  Building2,
  CircleHelp,
  KeyRound,
  LockKeyhole,
  Mail,
  Phone,
  UserRound,
  LoaderCircle,
} from 'lucide-react'
import { api, ApiError, setSession, isDemo } from '@/services/api'
import { roles, type Tokens, type CurrentUser, type Role } from '@/types'
import { Brand, Button, ErrorText, Modal, PasswordInput } from '@/components/ui'
import { landingPath } from '@/app/session'
import { useQueryClient } from '@tanstack/react-query'

const login = z.object({
  email: z.string().trim().email('Nhập địa chỉ email hợp lệ.').max(255),
  password: z.string().min(1, 'Vui lòng nhập mật khẩu.'),
})
const signup = login.extend({
  fullName: z.string().trim().min(1, 'Nhập họ tên của bạn.').max(150),
  phone: z.string().trim().max(30),
  invitationCode: z.string().trim().min(1, 'Nhập mã mời do ban quản lý cấp.'),
  password: z.string().min(8, 'Cần ít nhất 8 ký tự.').max(128, 'Tối đa 128 ký tự.'),
})
type Fields = z.infer<typeof login> & Partial<z.infer<typeof signup>>
export function Access({ create = false }: { create?: boolean }) {
  const navigate = useNavigate(),
    location = useLocation()
  const cache = useQueryClient()
  const saved = localStorage.getItem('bm.email') || ''
  const [remember, setRemember] = useState(!!saved)
  const [help, setHelp] = useState(false)
  const [error, setError] = useState('')
  function preview(role: Role) {
    cache.clear()
    setSession({ accessToken: role, refreshToken: '', expiresInSeconds: 0 })
    navigate(landingPath(role), { replace: true })
  }
  const {
    register,
    handleSubmit,
    setError: fieldError,
    formState: { errors, isSubmitting },
  } = useForm<Fields>({
    resolver: zodResolver(create ? signup : login),
    defaultValues: { email: create ? '' : (location.state?.email ?? saved) },
  })
  const submit = handleSubmit(async (fields) => {
    setError('')
    try {
      if (create) {
        await api('/auth/register', { method: 'POST', body: fields, public: true })
        navigate('/login', {
          replace: true,
          state: { email: fields.email, message: 'Đăng ký thành công. Hãy đăng nhập để tiếp tục.' },
        })
        return
      }
      const tokens = await api<Tokens>('/auth/login', {
        method: 'POST',
        body: fields,
        public: true,
      })
      cache.clear()
      setSession(tokens)
      const user = await api<CurrentUser>('/auth/me')
      if (user.status !== 'ACTIVE') throw new Error('Tài khoản chưa hoạt động.')
      if (remember) localStorage.setItem('bm.email', fields.email)
      else localStorage.removeItem('bm.email')
      cache.setQueryData(['session'], user)
      const from = location.state?.from
      navigate(
        typeof from === 'string' && /^\/(me|manage|admin|account|notifications)(\/|$)/.test(from)
          ? from
          : landingPath(user.role),
        { replace: true },
      )
    } catch (e) {
      setSession(null)
      if (e instanceof ApiError)
        for (const [name, message] of Object.entries(e.details))
          if (name in fields) fieldError(name as keyof Fields, { message })
      setError(e instanceof Error ? e.message : 'Vui lòng thử lại.')
    }
  })
  const input = (
    name: keyof Fields,
    label: string,
    placeholder: string,
    icon: React.ReactNode,
    autoComplete = 'off',
  ) => {
    const props = {
      ...register(name),
      placeholder,
      id: name,
      autoComplete,
      'aria-invalid': !!errors[name],
      'aria-describedby': errors[name] ? name + '-error' : undefined,
    }
    return (
      <div>
        <label htmlFor={name}>{label}</label>
        <div className="with-icon">
          {icon}
          {name === 'password' ? (
            <PasswordInput {...props} label="mật khẩu" />
          ) : (
            <input
              {...props}
              type={name === 'email' ? 'email' : name === 'phone' ? 'tel' : 'text'}
              className="control"
            />
          )}
        </div>
        {errors[name] && (
          <small className="text-red-700" id={name + '-error'}>
            {errors[name]?.message}
          </small>
        )}
      </div>
    )
  }
  return (
    <main className="access">
      <aside className="scene">
        <Brand />
        <h2 className="brand-desc">
          Hệ thống quản lý <br />
          chung cư Blue Moon
        </h2>
        <div className="skyline" aria-hidden="true">
          <i />
          <i />
          <i />
          <i />
          <i />
        </div>
      </aside>
      <section className="access-panel">
        <div className="flex justify-end">
          <button
            className="inline-flex gap-2 items-center text-sm font-semibold text-muted hover:text-primary"
            onClick={() => setHelp(true)}
          >
            <CircleHelp size={18} />
            Trợ giúp
          </button>
        </div>
        <div className={'auth-form ' + (create ? 'signup' : '')}>
          <h1>{isDemo ? 'Khám phá Blue Moon' : create ? 'Đăng ký cư dân' : 'Chào mừng trở lại'}</h1>
          <p className="mt-2 text-muted">
            {isDemo
              ? 'Chọn vai trò để xem giao diện và dữ liệu mẫu.'
              : create
                ? 'Sử dụng mã mời do ban quản lý cấp cho căn hộ.'
                : 'Đăng nhập để tiếp tục sử dụng Blue Moon.'}
          </p>
          {location.state?.message && !error && (
            <p className="mt-5 text-emerald-700 text-sm" role="status">
              {location.state.message}
            </p>
          )}
          {isDemo ? (
            <section className="role-list mt-8 space-y-3">
              {(Object.keys(roles) as Role[]).map((role) => (
                <Button
                  key={role}
                  onClick={() => preview(role)}
                  className="w-full py-4"
                  variant={role === 'MANAGER' ? 'default' : 'outline'}
                >
                  {role === 'ADMIN' ? (
                    <ShieldCheck />
                  ) : role === 'MANAGER' ? (
                    <Building2 />
                  ) : (
                    <UserRound />
                  )}
                  {roles[role]}
                  <ArrowRight />
                </Button>
              ))}
            </section>
          ) : (
            <>
              <form noValidate onSubmit={submit}>
                {create && input('fullName', 'Họ và tên', 'Nhập họ và tên', <UserRound />, 'name')}
                {input('email', 'Email', 'Nhập địa chỉ email', <Mail />, 'email')}
                {create &&
                  input('phone', 'Điện thoại (tùy chọn)', 'Nhập số điện thoại', <Phone />, 'tel')}
                {input(
                  'password',
                  'Mật khẩu',
                  create ? 'Tối thiểu 8 ký tự' : 'Nhập mật khẩu',
                  <LockKeyhole />,
                  create ? 'new-password' : 'current-password',
                )}
                {create ? (
                  input('invitationCode', 'Mã mời', 'Nhập mã mời', <KeyRound />)
                ) : (
                  <div className="flex items-center justify-between flex-wrap gap-2 text-sm">
                    <label className="flex items-center gap-2 font-medium! mb-0! cursor-pointer">
                      <input
                        type="checkbox"
                        className="size-4 accent-primary"
                        checked={remember}
                        onChange={(e) => {
                          setRemember(e.target.checked)
                          if (!e.target.checked) localStorage.removeItem('bm.email')
                        }}
                      />
                      Ghi nhớ email
                    </label>
                    <button type="button" className="link" onClick={() => setHelp(true)}>
                      Quên mật khẩu?
                    </button>
                  </div>
                )}
                <ErrorText error={error} />
                <Button
                  type="submit"
                  disabled={isSubmitting}
                  className="w-full text-base h-[52px] mt-1 shadow-lg shadow-blue-800/15"
                >
                  {isSubmitting ? <LoaderCircle className="animate-spin" /> : null}
                  {create ? 'Tạo tài khoản' : 'Đăng nhập'}
                  <ArrowRight />
                </Button>
              </form>
              <div className="auth-bottom">
                {create ? 'Đã có tài khoản?' : 'Bạn là cư dân mới?'}{' '}
                <Link className="link" to={create ? '/login' : '/register'}>
                  {create ? 'Đăng nhập' : 'Đăng ký bằng mã mời'}
                </Link>
              </div>
            </>
          )}
        </div>
        <footer className="text-center text-xs text-muted">
          © {new Date().getFullYear()} Blue Moon
        </footer>
      </section>
      {help && (
        <Modal title="Hỗ trợ tài khoản" onClose={() => setHelp(false)}>
          <div className="space-y-4 text-sm leading-6">
            <p>
              Quên mật khẩu hoặc tài khoản bị khóa? Hãy liên hệ ban quản lý tòa nhà để xác minh
              thông tin và được hỗ trợ truy cập.
            </p>
            <p>
              Cư dân mới cần mã mời còn hạn từ ban quản lý. Mỗi mã chỉ dùng được một lần cho căn hộ
              đã đăng ký.
            </p>
            <Button className="w-full" onClick={() => setHelp(false)}>
              Đã hiểu
            </Button>
          </div>
        </Modal>
      )}
    </main>
  )
}
