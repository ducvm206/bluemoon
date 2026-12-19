import { useState } from 'react'
import { KeyRound, Pencil } from 'lucide-react'
import { useUser } from '@/app/session'
import { Field, SaveForm } from '@/components/Forms'
import { Button, Result, Title } from '@/components/ui'
import { initials, date } from '@/lib/format'
import { useData } from '@/hooks/data'
import { roles, type Resident } from '@/types'
import { ProfileFields } from '@/features/residents/ProfileFields'

export function Account({ signOut }: { signOut: () => void }) {
  const user = useUser()
  const profile = useData<Resident>('/residents/me', user.role === 'RESIDENT')
  const [modal, setModal] = useState('')
  const close = () => setModal('')
  return (
    <>
      <Title name="Tài khoản của tôi" />
      <section className="panel">
        <div className="toolbar">
          <div className="flex gap-4 items-center">
            <span className="avatar">{initials(user.fullName)}</span>
            <div>
              <h2>{user.fullName}</h2>
              <p className="text-muted">{roles[user.role]}</p>
            </div>
          </div>
          <Button variant="outline" onClick={() => setModal('password')}>
            <KeyRound />
            Đổi mật khẩu
          </Button>
        </div>
        <div className="row flex-wrap">
          Email đăng nhập <b className="break-all">{user.email}</b>
        </div>
      </section>
      {user.role === 'RESIDENT' && (
        <Result value={profile}>
          {(p) => (
            <section className="panel">
              <div className="toolbar">
                <h2>Hồ sơ cư dân</h2>
                <Button onClick={() => setModal('edit')}>
                  <Pencil />
                  Chỉnh sửa
                </Button>
              </div>
              {Object.entries({
                'Họ và tên': p.fullName,
                'Email liên hệ': p.email,
                'Điện thoại': p.phone,
                'Ngày sinh': date(p.dateOfBirth),
                'Số giấy tờ': p.identityNumber,
                'Liên hệ khẩn cấp': p.emergencyContactName,
                'Số liên hệ khẩn cấp': p.emergencyContactPhone,
              }).map(([label, v]) => (
                <div className="row flex-wrap" key={label}>
                  {label}
                  <b className="break-all">{v || '—'}</b>
                </div>
              ))}
              {modal === 'edit' && (
                <SaveForm title="Cập nhật hồ sơ" path="/residents/me" method="PUT" onClose={close}>
                  <ProfileFields profile={p} />
                </SaveForm>
              )}
            </section>
          )}
        </Result>
      )}
      {modal === 'password' && (
        <SaveForm
          title="Đổi mật khẩu"
          path="/auth/change-password"
          onClose={close}
          onSuccess={signOut}
          submit="Đổi mật khẩu"
        >
          <Field
            name="currentPassword"
            label="Mật khẩu hiện tại"
            type="password"
            auto="current-password"
            wide
          />
          <Field name="newPassword" label="Mật khẩu mới (8–128 ký tự)" type="password" wide />
          <p className="col-span-full text-muted text-sm">
            Bạn cần đăng nhập lại sau khi đổi mật khẩu.
          </p>
        </SaveForm>
      )}
    </>
  )
}
