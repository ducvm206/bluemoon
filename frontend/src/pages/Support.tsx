import { useState } from 'react'
import { Plus, MailOpen, Send } from 'lucide-react'
import { Collection, Select, HousingFilter, aptOptions } from '@/components/Collection'
import { Field, SaveForm } from '@/components/Forms'
import { Badge, Button, ErrorText, Empty, Table, Title, Result, Modal } from '@/components/ui'
import { useAll, useSave } from '@/hooks/data'
import { date, labels } from '@/lib/format'
import { useUser } from '@/app/session'
import type { Apartment, User, Resident, Notice } from '@/types'
type Ticket = {
  id: string
  title: string
  description: string
  category: string | null
  priority: string
  status: string
  assignedTo: string | null
  resolutionNotes: string | null
  submittedAt: string
  apartmentId: string
}
type Log = {
  id: number
  entityType: string
  entityId: string
  action: string
  userId: string
  createdAt: string
  oldValues: unknown
  newValues: unknown
}
export function Notices() {
  const [send, show] = useState(false)
  const [message, alert] = useState('')
  const [recipients, change] = useState<string[]>([])
  const people = useAll<Resident>('/residents', send)
  const mark = useSave()
  const user = useUser()
  return (
    <>
      <Title name="Thông báo">
        {user.role !== 'RESIDENT' && (
          <Button
            onClick={() => {
              change([])
              show(true)
              alert('')
            }}
          >
            <Send />
            Gửi thông báo
          </Button>
        )}
      </Title>
      {message && (
        <p role="status" className="text-emerald-800">
          {message}
        </p>
      )}
      <ErrorText error={mark.error} />
      <section className="panel">
        <Collection<Notice> path="/notifications">
          {(items) =>
            items.length ? (
              items.map((n) => (
                <article className="border-b border-line p-5 space-y-2" key={n.id}>
                  <div className="flex flex-wrap justify-between gap-2">
                    <h2>
                      {!n.read && (
                        <span className="inline-block size-2 bg-primary mr-2 rounded-full" />
                      )}
                      {n.title}
                    </h2>
                    <span className="text-muted text-sm">{date(n.createdAt)}</span>
                  </div>
                  <p className="whitespace-pre-line break-words">{n.message}</p>
                  {!n.read && (
                    <Button
                      variant="ghost"
                      className="text-primary px-0"
                      disabled={mark.isPending}
                      onClick={() => mark.mutate({ path: '/notifications/' + n.id + '/read' })}
                    >
                      <MailOpen />
                      Đánh dấu đã đọc
                    </Button>
                  )}
                </article>
              ))
            ) : (
              <Empty>Chưa có thông báo</Empty>
            )
          }
        </Collection>
      </section>
      {send && (
        <SaveForm<Notice[]>
          title="Gửi thông báo"
          path="/notifications"
          submit={'Gửi đến ' + recipients.length + ' người'}
          onClose={() => show(false)}
          onSuccess={(r) => alert('Đã gửi ' + r.length + ' thông báo.')}
          transform={(v) => ({ ...v, recipientUserIds: recipients })}
        >
          <Field name="title" label="Tiêu đề" wide limit={200} />
          <Field
            name="type"
            label="Loại thông báo"
            choices={Object.entries({
              GENERAL: 'Chung',
              INVOICE: 'Hóa đơn',
              PAYMENT: 'Thanh toán',
              MAINTENANCE: 'Sửa chữa',
              SYSTEM: 'Hệ thống',
            })}
            value="GENERAL"
            wide
          />
          <Field name="message" type="textarea" label="Nội dung" wide />
          <div className="col-span-full">
            <label htmlFor="recipient">Người nhận · giữ Ctrl để chọn nhiều cư dân</label>
            <Result value={people}>
              {(rows) => (
                <select
                  required
                  multiple
                  className="control"
                  id="recipient"
                  value={recipients}
                  onChange={(e) => change(Array.from(e.target.selectedOptions, (o) => o.value))}
                >
                  {rows
                    .filter((r) => r.userId)
                    .map((r) => (
                      <option key={r.id} value={r.userId!}>
                        {r.fullName} ·{' '}
                        {r.apartments.find((a) => !a.endDate)?.apartmentNumber || r.email}
                      </option>
                    ))}
                </select>
              )}
            </Result>
          </div>
        </SaveForm>
      )}
    </>
  )
}
const statuses = ['SUBMITTED', 'IN_PROGRESS', 'RESOLVED', 'REJECTED']
export function Maintenance() {
  const user = useUser()
  const resident = user.role === 'RESIDENT'
  const [status, select] = useState('')
  const [scope, choose] = useState({ buildingId: '', apartmentId: '' })
  const [ticket, set] = useState<Ticket | null>()
  const units = useAll<Apartment>('/apartments')
  const users = useAll<User>('/admin/users', user.role === 'ADMIN' && !!ticket)
  const close = () => set(undefined)
  const assignees: [string, string][] =
    user.role === 'ADMIN'
      ? (users.data ?? []).filter((u) => u.role !== 'RESIDENT').map((u) => [u.id, u.fullName])
      : [[user.id, 'Tôi · ' + user.fullName]]
  if (ticket?.assignedTo && !assignees.some(([id]) => id === ticket.assignedTo))
    assignees.push([ticket.assignedTo, 'Người đang phụ trách'])
  return (
    <>
      <Title name="Yêu cầu sửa chữa">
        {resident && (
          <Button onClick={() => set(null)}>
            <Plus />
            Gửi yêu cầu
          </Button>
        )}
      </Title>
      <section className="panel">
        <div className="toolbar">
          <div className="filters">
            {!resident && <HousingFilter value={scope} change={choose} />}
            <Select label="Tất cả trạng thái" choices={statuses} value={status} change={select} />
          </div>
        </div>
        <Collection<Ticket> path="/maintenance-requests" params={{ ...scope, status }}>
          {(rows) => (
            <Table
              heads={['Yêu cầu', 'Căn hộ', 'Ngày gửi', 'Ưu tiên', 'Trạng thái', '']}
              empty={!rows.length}
            >
              {rows.map((t) => (
                <tr key={t.id}>
                  <td className="whitespace-normal max-w-xs">
                    <b>{t.title}</b>
                  </td>
                  <td>{units.data?.find((u) => u.id === t.apartmentId)?.apartmentNumber || '—'}</td>
                  <td>{date(t.submittedAt)}</td>
                  <td>{labels[t.priority]}</td>
                  <td>
                    <Badge status={t.status} />
                  </td>
                  <td>
                    <Button variant="outline" onClick={() => set(t)}>
                      Chi tiết
                    </Button>
                  </td>
                </tr>
              ))}
            </Table>
          )}
        </Collection>
      </section>
      {ticket === null && resident && (
        <SaveForm
          title="Gửi yêu cầu sửa chữa"
          path="/maintenance-requests"
          submit="Gửi yêu cầu"
          onClose={close}
        >
          <Field name="apartmentId" label="Căn hộ" choices={aptOptions(units.data)} wide />
          <Field name="title" label="Tiêu đề" limit={200} wide />
          <Field name="category" label="Hạng mục" optional limit={50} />
          <Field
            name="priority"
            label="Ưu tiên"
            choices={['LOW', 'MEDIUM', 'HIGH', 'URGENT']}
            value="MEDIUM"
          />
          <Field name="description" label="Mô tả" type="textarea" wide />
        </SaveForm>
      )}
      {ticket &&
        (resident ? (
          <Modal title={ticket.title} onClose={close}>
            <Badge status={ticket.status} />
            <p className="mt-4 mb-5">{ticket.description}</p>
            <b>Kết quả xử lý</b>
            <p>{ticket.resolutionNotes || 'Chưa có phản hồi'}</p>
          </Modal>
        ) : (
          <SaveForm
            title={ticket.title}
            path={'/maintenance-requests/' + ticket.id}
            method="PATCH"
            onClose={close}
          >
            <p className="col-span-full">
              {ticket.category && <b>{ticket.category} · </b>}
              {ticket.description}
            </p>
            <Field name="status" label="Trạng thái" choices={statuses} value={ticket.status} />
            <Field
              name="assignedTo"
              label="Phụ trách"
              choices={assignees}
              value={ticket.assignedTo}
              optional
            />
            <Field
              name="resolutionNotes"
              type="textarea"
              value={ticket.resolutionNotes}
              label="Nội dung xử lý"
              wide
              optional
            />
          </SaveForm>
        ))}
    </>
  )
}
export function Audit() {
  const user = useUser()
  const [filter, set] = useState<Record<string, string>>({})
  const [item, select] = useState<Log>()
  return (
    <>
      <Title
        name="Nhật ký hoạt động"
        desc={user.role === 'MANAGER' ? 'Lịch sử thao tác của bạn' : 'Lịch sử thao tác hệ thống'}
      />
      <section className="panel">
        <form
          className="filters p-5"
          onSubmit={(e) => {
            e.preventDefault()
            const f = new FormData(e.currentTarget)
            set(Object.fromEntries([...f].map(([k, v]) => [k, String(v).trim()])))
          }}
        >
          <input
            className="control"
            name="entityType"
            placeholder="Loại đối tượng"
            aria-label="Loại đối tượng"
          />
          <input
            className="control"
            name="entityId"
            placeholder="Mã đối tượng"
            aria-label="Mã đối tượng"
          />
          {user.role === 'ADMIN' && (
            <input
              className="control"
              name="userId"
              placeholder="Mã người dùng"
              aria-label="Mã người dùng"
            />
          )}
          <Button type="submit">Lọc</Button>
        </form>
        <Collection<Log> path="/audit-logs" params={filter}>
          {(rows) => (
            <Table heads={['Thời gian', 'Thao tác', 'Đối tượng', '']} empty={!rows.length}>
              {rows.map((l) => (
                <tr key={l.id}>
                  <td>{new Date(l.createdAt).toLocaleString('vi-VN')}</td>
                  <td>{l.action}</td>
                  <td>{l.entityType}</td>
                  <td>
                    <Button variant="outline" onClick={() => select(l)}>
                      Chi tiết
                    </Button>
                  </td>
                </tr>
              ))}
            </Table>
          )}
        </Collection>
      </section>
      {item && (
        <Modal title="Chi tiết nhật ký" onClose={() => select(undefined)}>
          <div className="space-y-3 text-sm break-all">
            <p>Người thao tác · {item.userId}</p>
            <p>Đối tượng · {item.entityId}</p>
            <b>Trước thay đổi</b>
            <pre className="whitespace-pre-wrap">
              {JSON.stringify(item.oldValues ?? {}, null, 2)}
            </pre>
            <b>Sau thay đổi</b>
            <pre className="whitespace-pre-wrap">
              {JSON.stringify(item.newValues ?? {}, null, 2)}
            </pre>
          </div>
        </Modal>
      )}
    </>
  )
}
