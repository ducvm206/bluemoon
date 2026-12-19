import { Field } from '@/components/Forms'
import type { Resident } from '@/types'
export function ProfileFields({ profile }: { profile?: Resident }) {
  return (
    <>
      <Field name="fullName" label="Họ và tên" value={profile?.fullName} wide limit={150} />
      <Field
        name="phone"
        label="Điện thoại"
        type="tel"
        optional
        value={profile?.phone}
        limit={30}
      />
      <Field
        name="email"
        label="Email liên hệ"
        type="email"
        optional
        value={profile?.email}
        limit={255}
      />
      <Field
        name="identityNumber"
        label="Số giấy tờ"
        value={profile?.identityNumber}
        optional
        limit={50}
      />
      <Field
        name="dateOfBirth"
        label="Ngày sinh"
        type="date"
        value={profile?.dateOfBirth}
        optional
      />
      <Field
        name="emergencyContactName"
        label="Liên hệ khẩn cấp"
        value={profile?.emergencyContactName}
        optional
        limit={150}
      />
      <Field
        name="emergencyContactPhone"
        label="Số liên hệ khẩn cấp"
        type="tel"
        value={profile?.emergencyContactPhone}
        optional
        limit={30}
      />
    </>
  )
}
