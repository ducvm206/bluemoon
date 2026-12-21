import { useState } from 'react'
import { Link } from 'react-router-dom'
import { Copy, Plus, Check } from 'lucide-react'
import { Button, Title, Badge, Table, Modal, Result, Empty, ErrorText } from '@/components/ui'
import { Field, SaveForm } from '@/components/Forms'
import { Select, SearchableCollection, aptOptions } from '@/components/Collection'
import { useAll, useData } from '@/hooks/data'
import { useUser } from '@/app/session'
import { ProfileFields } from '@/features/residents/ProfileFields'
import type { User, Building, Resident, Apartment, Residency } from '@/types'
import { date, labels } from '@/lib/format'

function Relation() {
  return (
    <>
      <Field
        name="relationship"
        label="Quan hệ với căn hộ"
        choices={['OWNER', 'TENANT', 'FAMILY_MEMBER', 'OTHER']}
        value="OWNER"
        wide
      />
      <label className="col-span-full flex gap-2">
        <input type="checkbox" name="primary" />
        Đại diện căn hộ
      </label>
    </>
  )
}
function Actions({ edit, remove }: { edit: () => void; remove?: () => void }) {
  return (
    <>
      <Button variant="outline" onClick={edit}>
        Sửa
      </Button>
      {remove && (
        <Button variant="ghost" className="text-red-700" onClick={remove}>
          Xóa
        </Button>
      )}
    </>
  )
}
function Delete({ path, name, close }: { path: string; name: string; close: () => void }) {
  return (
    <SaveForm title="Xác nhận xóa" path={path} method="DELETE" onClose={close} submit="Xóa">
      <p className="col-span-full">Xóa {name}? Thao tác này không thể hoàn tác.</p>
    </SaveForm>
  )
}
export function Buildings() {
  const user = useUser()
  const [selected, set] = useState<Building>()
  const [mode, open] = useState('')
  const managers = useAll<User>('/admin/users', user.role === 'ADMIN' && mode === 'form')
  const close = () => open('')
  const path = '/buildings' + (selected ? '/' + selected.id : '')
  return (
    <>
      <Title name="Tòa nhà">
        <Button
          onClick={() => {
            set(undefined)
            open('form')
          }}
        >
          <Plus />
          Thêm tòa nhà
        </Button>
      </Title>
      <section className="panel">
        <SearchableCollection<Building>
          path="/buildings"
          placeholder="Tìm tên tòa, địa chỉ, người phụ trách"
          fields={(b) => [b.name, b.address, b.managerName]}
        >
          {(rows) => (
            <Table heads={['Tên tòa nhà', 'Địa chỉ', 'Phụ trách', '']} empty={!rows.length}>
              {rows.map((b) => (
                <tr key={b.id}>
                  <td>
                    <b>{b.name}</b>
                    <p className="text-xs text-muted max-w-56 whitespace-normal">{b.description}</p>
                  </td>
                  <td>{b.address}</td>
                  <td>{b.managerName || '—'}</td>
                  <td>
                    <Actions
                      edit={() => {
                        set(b)
                        open('form')
                      }}
                      remove={() => {
                        set(b)
                        open('delete')
                      }}
                    />
                  </td>
                </tr>
              ))}
            </Table>
          )}
        </SearchableCollection>
      </section>
      {mode === 'form' && (
        <SaveForm
          title={selected ? 'Sửa tòa nhà' : 'Thêm tòa nhà'}
          path={path}
          method={selected ? 'PUT' : 'POST'}
          onClose={close}
        >
          <Field name="name" label="Tên tòa nhà" value={selected?.name} limit={120} wide />
          <Field name="address" label="Địa chỉ" value={selected?.address} wide />
          {user.role === 'ADMIN' && (
            <Result value={managers}>
              {(rows) => (
                <Field
                  name="managerId"
                  label="Người quản lý"
                  choices={rows
                    .filter((m) => m.role === 'MANAGER')
                    .map((m) => [m.id, m.fullName + ' · ' + m.email])}
                  value={selected?.managerId}
                  wide
                  optional
                />
              )}
            </Result>
          )}
          <Field
            type="textarea"
            name="description"
            label="Mô tả"
            value={selected?.description}
            wide
            optional
          />
        </SaveForm>
      )}
      {mode === 'delete' && selected && <Delete path={path} close={close} name={selected.name} />}
    </>
  )
}
export function Apartments() {
  const [filter, change] = useState('')
  const [selected, set] = useState<Apartment>()
  const [mode, open] = useState('')
  const [code, show] = useState('')
  const [copied, copy] = useState(false)
  const buildings = useAll<Building>('/buildings')
  const choices: [string, string][] = buildings.data?.map((b) => [b.id, b.name]) ?? []
  const close = () => open('')
  const path = '/apartments' + (selected ? '/' + selected.id : '')
  return (
    <>
      <Title name="Căn hộ">
        <Button
          onClick={() => {
            set(undefined)
            open('form')
          }}
        >
          <Plus />
          Thêm căn hộ
        </Button>
      </Title>
      <section className="panel">
        <SearchableCollection<Apartment>
          path="/apartments"
          params={{ buildingId: filter }}
          placeholder="Tìm mã căn hộ, tên tòa"
          fields={(a) => [a.apartmentNumber, a.buildingName]}
          filters={
            <>
              <Select label="Tất cả tòa nhà" choices={choices} value={filter} change={change} />
              <ErrorText error={buildings.error} />
            </>
          }
        >
          {(rows) => (
            <Table
              heads={['Căn hộ', 'Tòa nhà', 'Tầng', 'Diện tích', 'Trạng thái', '']}
              empty={!rows.length}
            >
              {rows.map((a) => (
                <tr key={a.id}>
                  <td>
                    <b>{a.apartmentNumber}</b>
                  </td>
                  <td>{a.buildingName}</td>
                  <td>{a.floorNumber ?? '—'}</td>
                  <td>{a.areaSqm ? a.areaSqm + ' m²' : '—'}</td>
                  <td>
                    <Badge status={a.status} />
                  </td>
                  <td className="space-x-1">
                    <Button
                      variant="ghost"
                      className="text-primary"
                      onClick={() => {
                        set(a)
                        open('invite')
                      }}
                    >
                      Cấp mã mời
                    </Button>
                    <Actions
                      edit={() => {
                        set(a)
                        open('form')
                      }}
                      remove={() => {
                        set(a)
                        open('delete')
                      }}
                    />
                  </td>
                </tr>
              ))}
            </Table>
          )}
        </SearchableCollection>
      </section>
      {mode === 'form' && (
        <SaveForm
          title={selected ? 'Sửa căn hộ' : 'Thêm căn hộ'}
          path={path}
          method={selected ? 'PUT' : 'POST'}
          onClose={close}
        >
          <Field
            name="buildingId"
            label="Tòa nhà"
            value={selected?.buildingId || filter}
            choices={choices}
            wide
          />
          <Field
            name="apartmentNumber"
            label="Số căn hộ"
            value={selected?.apartmentNumber}
            limit={30}
          />
          <Field
            name="floorNumber"
            label="Tầng"
            type="number"
            value={selected?.floorNumber}
            min={0}
            optional
          />
          <Field
            name="areaSqm"
            label="Diện tích (m²)"
            type="number"
            step={0.01}
            min={0.01}
            value={selected?.areaSqm}
          />
          <Field
            name="status"
            label="Trạng thái"
            choices={['AVAILABLE', 'OCCUPIED', 'MAINTENANCE']}
            value={selected?.status ?? 'AVAILABLE'}
          />
          <Field
            name="description"
            label="Mô tả"
            type="textarea"
            value={selected?.description}
            wide
            optional
          />
        </SaveForm>
      )}
      {mode === 'invite' && selected && (
        <SaveForm<{ code: string }>
          title={'Mời cư dân · ' + selected.apartmentNumber}
          path="/invitations"
          onClose={close}
          submit="Tạo mã mời"
          onSuccess={(r) => {
            show(r.code)
            copy(false)
          }}
          transform={(v) => ({
            ...v,
            apartmentId: selected.id,
            expiresAt: new Date(String(v.expiresAt)).toISOString(),
          })}
        >
          <Relation />
          <Field name="expiresAt" label="Hạn sử dụng" type="datetime-local" wide />
        </SaveForm>
      )}
      {code && (
        <Modal title="Mã mời đăng ký" onClose={() => show('')}>
          <p className="text-muted text-sm">Mã chỉ dùng một lần. Hãy sao chép trước khi đóng.</p>
          <code className="block p-4 rounded-xl my-4 break-all bg-blue-50">{code}</code>
          <Button
            onClick={async () => {
              await navigator.clipboard.writeText(code)
              copy(true)
            }}
          >
            {copied ? <Check /> : <Copy />}
            {copied ? 'Đã sao chép' : 'Sao chép mã'}
          </Button>
        </Modal>
      )}
      {mode === 'delete' && selected && (
        <Delete path={path} name={'căn ' + selected.apartmentNumber} close={close} />
      )}
    </>
  )
}
function History({ links, end }: { links: Residency[]; end?: (id: string) => void }) {
  return links.length ? (
    <>
      {links.map((l) => (
        <div className="row flex-wrap" key={l.apartmentId + l.startDate}>
          <div>
            <b>
              {l.apartmentNumber} · {labels[l.relationship]}
              {l.primary ? ' · Đại diện' : ''}
            </b>
            <p className="text-muted">
              {date(l.startDate)} – {l.endDate ? date(l.endDate) : 'Hiện tại'}
            </p>
          </div>
          {end &&
            !l.endDate &&
            (l.linkId ? (
              <Button variant="outline" onClick={() => end(l.linkId!)}>
                Kết thúc
              </Button>
            ) : (
              <small className="text-muted">Chưa có mã liên kết để kết thúc cư trú.</small>
            ))}
        </div>
      ))}
    </>
  ) : (
    <Empty>Chưa có liên kết căn hộ.</Empty>
  )
}
export function MyApartment() {
  const units = useAll<Apartment>('/apartments')
  const profile = useData<Resident>('/residents/me')
  return (
    <>
      <Title name="Căn hộ của tôi" />
      <Result value={units}>
        {(rows) =>
          rows.length ? (
            rows.map((a) => (
              <div className="panel" key={a.id}>
                <div className="home-panel">
                  <h2>{a.buildingName}</h2>
                  <p className="text-3xl font-extrabold">{a.apartmentNumber}</p>
                </div>
                <div className="row">
                  Tầng {a.floorNumber ?? '—'} · {a.areaSqm ?? '—'} m²
                  <Badge status={a.status} />
                </div>
                {a.description && <p className="row">{a.description}</p>}
              </div>
            ))
          ) : (
            <Empty>Chưa liên kết căn hộ</Empty>
          )
        }
      </Result>
      <section className="panel">
        <h2 className="p-5">Lịch sử cư trú</h2>
        <Result value={profile}>{(p) => <History links={p.apartments} />}</Result>
      </section>
      <Link className="link" to="/me/profile">
        Xem hồ sơ của tôi →
      </Link>
    </>
  )
}
export function Residents() {
  const user = useUser()
  const [selected, set] = useState<Resident>()
  const [mode, open] = useState('')
  const [link, setLink] = useState('')
  const close = () => open('')
  const units = useAll<Apartment>('/apartments', mode === 'link')
  const accounts = useAll<User>('/admin/users', mode === 'form' && user.role === 'ADMIN')
  const path = '/residents' + (selected ? '/' + selected.id : '')
  return (
    <>
      <Title name="Cư dân" desc="Cấp mã cho cư dân tự đăng ký tại mục Căn hộ.">
        <Button
          onClick={() => {
            set(undefined)
            open('form')
          }}
        >
          <Plus />
          Thêm hồ sơ
        </Button>
      </Title>
      <section className="panel">
        <SearchableCollection<Resident>
          path="/residents"
          placeholder="Tìm họ tên, điện thoại, email, mã căn hộ"
          fields={(r) => [
            r.fullName,
            r.phone,
            r.email,
            ...r.apartments.filter((a) => !a.endDate).map((a) => a.apartmentNumber),
          ]}
        >
          {(rows) => (
            <Table
              heads={['Họ tên', 'Điện thoại', 'Căn hiện tại', 'Email', '']}
              empty={!rows.length}
            >
              {rows.map((r) => (
                <tr key={r.id}>
                  <td>
                    <b>{r.fullName}</b>
                  </td>
                  <td>{r.phone || '—'}</td>
                  <td>
                    {r.apartments
                      .filter((a) => !a.endDate)
                      .map((a) => a.apartmentNumber)
                      .join(', ') || '—'}
                  </td>
                  <td>{r.email || '—'}</td>
                  <td>
                    <Button
                      variant="outline"
                      onClick={() => {
                        set(r)
                        open('detail')
                      }}
                    >
                      Chi tiết
                    </Button>
                  </td>
                </tr>
              ))}
            </Table>
          )}
        </SearchableCollection>
      </section>
      {mode === 'form' && (
        <SaveForm<Resident>
          title={selected ? 'Sửa hồ sơ' : 'Thêm hồ sơ'}
          path={path}
          method={selected ? 'PUT' : 'POST'}
          onClose={close}
          transform={(v) => ({ userId: selected?.userId, ...v })}
          onSuccess={(r) => {
            if (!selected) {
              set(r)
              open('link')
            }
          }}
        >
          <ProfileFields profile={selected} />
          {user.role === 'ADMIN' && (
            <Result value={accounts}>
              {(users) => (
                <Field
                  name="userId"
                  label="Tài khoản cư dân"
                  value={selected?.userId}
                  optional
                  wide
                  choices={users.filter((u) => u.role === 'RESIDENT').map((u) => [u.id, u.email])}
                />
              )}
            </Result>
          )}
        </SaveForm>
      )}
      {mode === 'detail' && selected && (
        <Modal title={selected.fullName} onClose={close}>
          <div className="mb-4 text-sm space-y-2 break-words">
            <p>Điện thoại · {selected.phone || '—'}</p>
            <p>Email · {selected.email || '—'}</p>
            <p>Ngày sinh · {date(selected.dateOfBirth)}</p>
            <p>
              Liên hệ khẩn cấp · {selected.emergencyContactName || '—'}{' '}
              {selected.emergencyContactPhone}
            </p>
          </div>
          <p className="font-bold mb-2">Lịch sử cư trú</p>
          <History
            links={selected.apartments}
            end={(id) => {
              setLink(id)
              open('end')
            }}
          />
          <div className="flex flex-wrap gap-2 mt-5">
            <Actions
              edit={() => open('form')}
              remove={!selected.apartments.length ? () => open('delete') : undefined}
            />
            {!selected.apartments.some((a) => !a.endDate) && (
              <Button onClick={() => open('link')}>Gắn căn hộ</Button>
            )}
            {user.role === 'MANAGER' && selected.userId && (
              <Button variant="danger" onClick={() => open('account')}>
                Xóa tài khoản
              </Button>
            )}
          </div>
        </Modal>
      )}
      {mode === 'link' && (
        <SaveForm
          title={'Gắn căn hộ · ' + selected?.fullName}
          path={path + '/apartments'}
          onClose={close}
          submit="Gắn căn hộ"
        >
          <div className="col-span-full">
            <ErrorText error={units.error} />
          </div>
          <Field name="apartmentId" label="Căn hộ" choices={aptOptions(units.data)} wide />
          <Relation />
          <Field name="startDate" label="Ngày bắt đầu" type="date" wide />
        </SaveForm>
      )}
      {mode === 'end' && (
        <SaveForm
          title="Kết thúc cư trú"
          path={'/residents/apartment-residencies/' + link + '/end'}
          method="PATCH"
          onClose={close}
        >
          <Field type="date" name="endDate" label="Ngày kết thúc" wide />
        </SaveForm>
      )}
      {mode === 'delete' && selected && (
        <Delete path={path} name={'hồ sơ ' + selected.fullName} close={close} />
      )}
      {mode === 'account' && selected && (
        <Delete
          path={'/users/' + selected.userId}
          name={'tài khoản đăng nhập của ' + selected.fullName}
          close={close}
        />
      )}
    </>
  )
}
