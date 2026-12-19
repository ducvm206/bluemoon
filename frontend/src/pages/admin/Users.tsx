import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, LockKeyhole, Pencil, Plus, Trash2, UnlockKeyhole } from 'lucide-react'
import { Badge, Button, Result, Title, Table, Pager } from '@/components/ui'
import { Field, SaveForm } from '@/components/Forms'
import { useData } from '@/hooks/data'
import { roles, type User, type Page } from '@/types'
import { date, initials } from '@/lib/format'
import { useUser } from '@/app/session'
import { useNavigate } from 'react-router-dom'
export function Users() {
  const [page, setPage] = useState(0)
  const data = useData<Page<User>>('/admin/users?page=' + page + '&size=10')
  const [create, toggle] = useState(false)
  const navigate = useNavigate()
  return (
    <>
      <Title name="Tài khoản" desc="Quản lý quyền truy cập hệ thống">
        <Button onClick={() => toggle(true)}>
          <Plus />
          Tạo tài khoản
        </Button>
      </Title>
      <section className="panel">
        <Result value={data}>
          {(users) => (
            <>
              <Table
                heads={['Người dùng', 'Vai trò', 'Trạng thái', 'Đăng nhập gần nhất', '']}
                empty={!users.items.length}
              >
                {users.items.map((u) => (
                  <tr key={u.id}>
                    <td>
                      <Link to={u.id} className="flex gap-3 items-center">
                        <span className="avatar">{initials(u.fullName)}</span>
                        <div>
                          <b>{u.fullName}</b>
                          <p className="text-muted text-xs mt-1">{u.email}</p>
                        </div>
                      </Link>
                    </td>
                    <td>{roles[u.role]}</td>
                    <td>
                      <Badge status={u.status} />
                    </td>
                    <td>{date(u.lastLoginAt)}</td>
                    <td>
                      <Link className="link" to={u.id}>
                        Chi tiết
                      </Link>
                    </td>
                  </tr>
                ))}
              </Table>
              <Pager data={users} onPage={setPage} />
            </>
          )}
        </Result>
      </section>
      {create && (
        <SaveForm<User>
          title="Tạo tài khoản"
          path="/admin/users"
          submit="Tạo tài khoản"
          onClose={() => toggle(false)}
          onSuccess={(u) => navigate(u.id)}
          transform={(v) => ({ ...v, email: String(v.email).toLowerCase() })}
        >
          <Field name="email" label="Email" type="email" limit={255} wide />
          <Field name="password" label="Mật khẩu (8–128 ký tự)" type="password" wide />
          <Field name="fullName" label="Họ và tên" limit={150} wide />
          <Field name="phone" label="Điện thoại" type="tel" optional limit={30} />
          <Field name="role" label="Vai trò" choices={Object.entries(roles)} />
        </SaveForm>
      )}
    </>
  )
}
export function UserDetail() {
  const { id } = useParams()
  const path = '/admin/users/' + id
  const data = useData<User>(path)
  const me = useUser()
  const [action, set] = useState('')
  const navigate = useNavigate()
  const close = () => set('')
  return (
    <>
      <Link className="link inline-flex items-center gap-2" to="/admin/users">
        <ArrowLeft size={18} />
        Tài khoản
      </Link>
      <Result value={data}>
        {(u) => {
          const lock = u.status === 'ACTIVE'
          const text = lock ? 'Khóa tài khoản' : 'Kích hoạt tài khoản'
          return (
            <>
              <Title name={u.fullName}>
                <Badge status={u.status} />
              </Title>
              <section className="panel">
                {Object.entries({
                  'Vai trò': roles[u.role],
                  Email: u.email,
                  'Điện thoại': u.phone,
                  'Ngày tạo': date(u.createdAt),
                  'Đăng nhập gần nhất': date(u.lastLoginAt),
                }).map(([k, v]) => (
                  <div key={k} className="row flex-wrap">
                    {k}
                    <b className="break-all">{v || '—'}</b>
                  </div>
                ))}
                <div className="toolbar justify-start!">
                  <Button onClick={() => set('edit')}>
                    <Pencil />
                    Chỉnh sửa
                  </Button>
                  {u.id !== me.id && (
                    <>
                      <Button variant="outline" onClick={() => set('status')}>
                        {lock ? <LockKeyhole /> : <UnlockKeyhole />}
                        {text}
                      </Button>
                      <Button
                        variant="ghost"
                        className="text-red-700"
                        onClick={() => set('delete')}
                      >
                        <Trash2 />
                        Xóa
                      </Button>
                    </>
                  )}
                </div>
              </section>
              {action === 'edit' && (
                <SaveForm title="Chỉnh sửa tài khoản" path={path} method="PUT" onClose={close}>
                  <Field name="fullName" label="Họ và tên" value={u.fullName} wide limit={150} />
                  <Field
                    name="phone"
                    type="tel"
                    label="Điện thoại"
                    value={u.phone}
                    optional
                    wide
                    limit={30}
                  />
                  <Field
                    name="avatarUrl"
                    type="url"
                    label="Đường dẫn ảnh đại diện"
                    value={u.avatarUrl}
                    optional
                    wide
                  />
                </SaveForm>
              )}
              {action === 'status' && (
                <SaveForm
                  title={text}
                  path={path + '/status'}
                  method="PATCH"
                  transform={() => ({ status: lock ? 'LOCKED' : 'ACTIVE' })}
                  onClose={close}
                  submit="Xác nhận"
                >
                  <p className="col-span-full">
                    {text} của {u.email}?
                  </p>
                </SaveForm>
              )}
              {action === 'delete' && (
                <SaveForm
                  title="Xóa tài khoản"
                  path={path}
                  method="DELETE"
                  submit="Xóa tài khoản"
                  onClose={close}
                  onSuccess={() => navigate('/admin/users', { replace: true })}
                >
                  <p className="col-span-full">
                    Bạn sắp xóa tài khoản {u.email}. Thao tác này không thể hoàn tác.
                  </p>
                </SaveForm>
              )}
            </>
          )
        }}
      </Result>
    </>
  )
}
