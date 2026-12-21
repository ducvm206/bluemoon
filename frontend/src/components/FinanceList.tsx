import { useState, type ReactNode } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { useUser } from '@/app/session'
import { useAll } from '@/hooks/data'
import { api } from '@/services/api'
import { money, type Invoice, type Payment } from '@/lib/finance'
import { Button, Modal, Pager, Result } from './ui'

type Row = Invoice | Payment
export type Tick = (row: Row) => ReactNode
export const matchesCode = (code: string | undefined, search: string) =>
  (code ?? '').toLowerCase().includes(search.trim().toLowerCase())
export function CodeSearch({ value, change }: { value: string; change: (s: string) => void }) {
  return (
    <input
      className="control"
      type="search"
      aria-label="Tìm theo mã hộ"
      placeholder="Tìm mã hộ, ví dụ A101"
      value={value}
      onChange={(e) => change(e.target.value)}
    />
  )
}
export function eligible(row: Row) {
  return 'totalAmount' in row
    ? row.status === 'DRAFT'
    : row.method === 'MANUAL' && row.status === 'AWAITING_APPROVAL'
}
const amount = (r: Row) => ('totalAmount' in r ? r.totalAmount : r.amount)
const description = (r: Row) =>
  (r.apartmentNumber ?? '') + ' · ' + ('billingPeriod' in r ? r.billingPeriod.slice(0, 7) : r.id)
type Props<T extends Row> = {
  path: string
  search: string
  summary?: (rows: T[]) => ReactNode
  action?: 'issue' | 'approve'
  children: (rows: T[], tick?: Tick) => ReactNode
}
export function FinanceList<T extends Row>(props: Props<T>) {
  const list = useAll<T>(props.path)
  return (
    <Result value={list}>
      {(rows) => (
        <FinancePage
          key={props.path + '|' + props.search}
          {...props}
          rows={rows.filter((r) => matchesCode(r.apartmentNumber, props.search))}
        />
      )}
    </Result>
  )
}
function FinancePage<T extends Row>({ rows, children, action, summary }: Props<T> & { rows: T[] }) {
  const [page, go] = useState(0),
    [ids, select] = useState<string[]>([]),
    [pending, confirm] = useState<T[]>([]),
    [busy, setBusy] = useState(false),
    [message, report] = useState('')
  const user = useUser(),
    client = useQueryClient()
  const pages = Math.ceil(rows.length / 10),
    current = Math.min(page, Math.max(0, pages - 1))
  const visible = rows.slice(current * 10, current * 10 + 10)
  const allowed = rows.filter(eligible),
    selected = allowed.filter((r) => ids.includes(r.id))
  const onPage = visible.filter(eligible).map((r) => r.id)
  const issue = action === 'issue'
  const tick: Tick = (r) =>
    eligible(r) ? (
      <input
        type="checkbox"
        aria-label={'Chọn ' + description(r)}
        checked={ids.includes(r.id)}
        onChange={(e) =>
          select(e.target.checked ? [...ids, r.id] : ids.filter((id) => id !== r.id))
        }
      />
    ) : null
  async function submit() {
    if (busy || !action) return
    setBusy(true)
    const failed: string[] = []
    try {
      for (const row of pending) {
        try {
          await api('/' + (issue ? 'invoices' : 'payments') + '/' + row.id + '/' + action, {
            method: 'POST',
          })
        } catch (e) {
          failed.push(
            description(row) + ' · ' + (e instanceof Error ? e.message : 'Cần kiểm tra lại'),
          )
        }
      }
      report(
        'Thành công ' +
          (pending.length - failed.length) +
          '/' +
          pending.length +
          (failed.length ? ' · Chưa xác nhận được: ' + failed.join('; ') : ''),
      )
      select([])
      await client.invalidateQueries({ queryKey: [user.id] })
    } finally {
      setBusy(false)
      confirm([])
    }
  }
  return (
    <>
      {action && allowed.length > 0 && (
        <div className="filters">
          <label className="flex items-center gap-2">
            <input
              type="checkbox"
              disabled={!onPage.length}
              checked={!!onPage.length && onPage.every((id) => ids.includes(id))}
              onChange={(e) =>
                select([
                  ...ids.filter((id) => !onPage.includes(id)),
                  ...(e.target.checked ? onPage : []),
                ])
              }
            />
            Chọn trang này
          </label>
          <Button disabled={!selected.length} onClick={() => confirm(selected)}>
            Duyệt đã chọn ({selected.length})
          </Button>
          <Button variant="outline" onClick={() => confirm(allowed)}>
            Duyệt toàn bộ ({allowed.length})
          </Button>
        </div>
      )}
      {message && (
        <p className="p-4 break-words" role="status">
          {message}
        </p>
      )}
      {summary?.(rows)}
      {children(visible, action ? tick : undefined)}
      <Pager
        data={{
          items: visible,
          page: current,
          size: 10,
          totalPages: pages,
          totalElements: rows.length,
        }}
        onPage={go}
      />
      {pending.length > 0 && (
        <Modal
          title={issue ? 'Phát hành hóa đơn nháp' : 'Duyệt thanh toán thủ công'}
          onClose={() => {
            if (!busy) confirm([])
          }}
        >
          <p className="my-3 font-bold">
            {pending.length} {issue ? 'hóa đơn' : 'giao dịch'} ·{' '}
            {money(pending.reduce((sum, r) => sum + amount(r), 0))}
          </p>
          <p>
            {issue
              ? 'Cư dân có thể thanh toán sau khi phát hành.'
              : 'Chỉ xác nhận sau khi đã kiểm tra chứng từ và nhận đủ tiền.'}{' '}
            Danh sách có thể gồm nhiều trang theo bộ lọc hiện tại.
          </p>
          <ul className="my-4 max-h-60 overflow-y-auto divide-y divide-line">
            {pending.map((r) => (
              <li key={r.id} className="py-2 break-words">
                {description(r)} · {money(amount(r))}
              </li>
            ))}
          </ul>
          <Button disabled={busy} onClick={() => void submit()}>
            {busy ? 'Đang xử lý…' : issue ? 'Xác nhận phát hành' : 'Xác nhận duyệt'}
          </Button>
        </Modal>
      )}
    </>
  )
}
