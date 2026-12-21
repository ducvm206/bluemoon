import { CodeSearch, FinanceList, type Tick } from '@/components/FinanceList'
import { useState, useEffect } from 'react'
import { Link, useParams, useSearchParams, useNavigate } from 'react-router-dom'
import { useQueryClient } from '@tanstack/react-query'
import { useUser } from '@/app/session'
import { useAll, useData, useSave } from '@/hooks/data'
import { ApiError } from '@/services/api'
import { Badge, Button, Table, Title, Result, ErrorText } from '@/components/ui'
import { SaveForm } from '@/components/Forms'
import { Collection, Select } from '@/components/Collection'
import { date, query } from '@/lib/format'
import { money, payable, type Invoice, type Payment } from '@/lib/finance'
const formats = ['application/pdf', 'image/jpeg', 'image/png', 'image/webp']
export const validProof = (file: File) =>
  formats.includes(file.type) && file.size > 0 && file.size <= 10 * 1024 * 1024
const history = (
  <Link className="text-primary font-bold" to="/me/payments">
    Lịch sử thanh toán
  </Link>
)
export function Pay() {
  const { id } = useParams()
  const data = useData<Invoice>('/invoices/' + id)
  return (
    <>
      <Title name="Thanh toán hóa đơn">{history}</Title>
      <Result value={data}>
        {(i) =>
          payable(i) ? (
            <Checkout key={i.id} invoice={i} />
          ) : (
            <p>Hóa đơn này chưa thể thanh toán hoặc đã tất toán.</p>
          )
        }
      </Result>
    </>
  )
}
type Proof = { id: string; fileName: string }
type Session = { paymentId: string; checkoutUrl: string }
function Checkout({ invoice: i }: { invoice: Invoice }) {
  const user = useUser(),
    go = useNavigate()
  const [amount, set] = useState(String(i.remainingAmount)),
    [manual, choose] = useState(false),
    [proof, keep] = useState<Proof>(),
    [warning, warn] = useState('')
  const upload = useSave<Proof>(keep),
    remove = useSave(() => keep(undefined))
  const send = useSave<Payment | Session>((v) => {
    if ('checkoutUrl' in v) {
      sessionStorage.setItem(
        'checkout',
        JSON.stringify({ user: user.id, invoice: i.id, id: v.paymentId }),
      )
      window.location.assign(v.checkoutUrl)
    } else go('/me/payments/' + v.id, { replace: true })
  })
  const busy = send.isPending || send.isSuccess || upload.isPending || remove.isPending
  const retry = !!proof && send.isError
  const previous = useAll<Payment>('/payments/my-history', retry)
  const used = retry && previous.data?.some((p) => p.proof?.id === proof?.id)
  const blocked = retry && (used || !previous.data || previous.isFetching || !!previous.error)
  return (
    <form
      className="panel p-6 space-y-5 max-w-xl"
      onSubmit={(e) => {
        e.preventDefault()
        if (busy || blocked || (manual && !proof)) return
        send.mutate({
          path: manual ? '/payments/manual' : '/payments/checkout-session',
          body: {
            invoiceId: i.id,
            amount: Number(amount),
            ...(manual ? { proofAttachmentId: proof?.id } : {}),
          },
        })
      }}
    >
      <h2>
        {i.apartmentNumber} · {i.billingPeriod.slice(0, 7)} · Còn {money(i.remainingAmount)}
      </h2>
      <p>Khoản đang chờ xử lý vẫn giữ chỗ trong số dư. Kiểm tra lịch sử trước khi gửi lại.</p>
      <fieldset disabled={busy} className="space-y-4">
        <label>
          Phương thức
          <select
            className="control"
            value={manual ? 'manual' : 'stripe'}
            disabled={!!proof}
            onChange={(e) => choose(e.target.value === 'manual')}
          >
            <option value="stripe">Stripe thử nghiệm</option>
            <option value="manual">Chuyển khoản thủ công</option>
          </select>
        </label>
        <label>
          Số tiền (VND)
          <input
            className="control"
            required
            value={amount}
            type="number"
            min={manual ? 0.01 : 1}
            max={i.remainingAmount}
            step={manual ? 0.01 : 1}
            onChange={(e) => set(e.target.value)}
          />
        </label>
        {manual ? (
          proof ? (
            <div className="break-all">
              {proof.fileName}{' '}
              <Button
                variant="outline"
                onClick={() =>
                  remove.mutate({ path: '/payments/proof/' + proof.id, method: 'DELETE' })
                }
              >
                Gỡ chứng từ
              </Button>
            </div>
          ) : (
            <label>
              Chứng từ (PDF, JPEG, PNG, WebP · tối đa 10 MiB)
              <input
                className="control"
                type="file"
                accept={formats.join(',')}
                onChange={(e) => {
                  const file = e.target.files?.[0]
                  e.target.value = ''
                  if (!file) return
                  if (!validProof(file)) return warn('Tệp trống, sai định dạng hoặc quá 10 MiB.')
                  warn('')
                  const body = new FormData()
                  body.append('file', file)
                  upload.mutate({ path: '/payments/proof', body })
                }}
              />
            </label>
          )
        ) : (
          <p>Stripe chỉ nhận số nguyên VND. Chọn chuyển khoản thủ công để trả phần lẻ.</p>
        )}
        <Button type="submit" disabled={busy || blocked || (manual && !proof)}>
          {busy ? 'Đang xử lý…' : manual ? 'Gửi yêu cầu duyệt' : 'Đến Stripe'}
        </Button>
      </fieldset>
      {warning && <p role="alert">{warning}</p>}
      <ErrorText error={upload.error || remove.error || send.error} />
      {used && <p role="alert">Chứng từ đã được sử dụng. Xem {history}.</p>}
      {retry && previous.error && (
        <Button onClick={() => void previous.refetch()}>Kiểm tra lại chứng từ trong lịch sử</Button>
      )}
      {send.error instanceof ApiError && send.error.status === 409 && (
        <p>Giao dịch bị xung đột. Hãy kiểm tra {history} và số dư mới.</p>
      )}
    </form>
  )
}
export function Payments() {
  const [search, find] = useState('')
  const manager = useUser().role === 'MANAGER'
  const resident = useUser().role === 'RESIDENT'
  const [params] = useSearchParams(),
    [invoiceId, set] = useState(params.get('invoiceId') ?? ''),
    [status, filter] = useState('')
  return (
    <>
      <Title
        name={resident ? 'Lịch sử thanh toán' : 'Thanh toán'}
        desc="Chỉ giao dịch thành công được tính vào số tiền đã trả."
      />
      <section className="panel">
        {!resident && (
          <div className="filters">
            <CodeSearch value={search} change={find} />
            <input
              className="control"
              placeholder="Mã hóa đơn"
              aria-label="Mã hóa đơn"
              value={invoiceId}
              onChange={(e) => set(e.target.value.trim())}
            />
            <Select
              label="Tất cả trạng thái"
              choices={[
                'AWAITING_APPROVAL',
                'PENDING',
                'SUCCEEDED',
                'FAILED',
                'CANCELLED',
                'REJECTED',
                'REFUNDED',
              ]}
              value={status}
              change={filter}
            />
          </div>
        )}
        {resident ? (
          <Collection<Payment> path="/payments/my-history">
            {(rows) => <PaymentRows rows={rows} />}
          </Collection>
        ) : (
          <FinanceList<Payment>
            path={query('/payments', { invoiceId, status })}
            search={search}
            action={manager ? 'approve' : undefined}
          >
            {(rows, tick) => <PaymentRows rows={rows} tick={tick} />}
          </FinanceList>
        )}
      </section>
    </>
  )
}
export function PaymentRows({ rows, tick }: { rows: Payment[]; tick?: Tick }) {
  const root = useUser().role === 'RESIDENT' ? '/me' : '/manage'
  return (
    <Table
      heads={[
        ...(tick ? ['Chọn'] : []),
        'Mã hộ',
        'Ngày tạo',
        'Hóa đơn',
        'Phương thức',
        'Số tiền',
        'Trạng thái',
        '',
      ]}
      empty={!rows.length}
    >
      {rows.map((p) => (
        <tr key={p.id}>
          {tick && <td>{tick(p)}</td>}
          <td>{p.apartmentNumber}</td>
          <td>{date(p.createdAt)}</td>
          <td>
            <Link to={root + '/invoices/' + p.invoiceId}>{p.invoiceId}</Link>
          </td>
          <td>{p.method}</td>
          <td>{money(p.amount)}</td>
          <td>
            <Badge status={p.status} />
          </td>
          <td>
            <Link className="font-bold text-primary" to={root + '/payments/' + p.id}>
              Chi tiết
            </Link>
          </td>
        </tr>
      ))}
    </Table>
  )
}
function ProofView({ proof }: { proof: Proof }) {
  const [open, set] = useState(false)
  const data = useData<{ mimeType: string; content: string }>(
    '/payments/proof/' + proof.id + '/content',
    open,
  )
  const [url, show] = useState('')
  useEffect(() => {
    if (!open || !data.data || !formats.includes(data.data.mimeType)) return
    const blob = new Blob([Uint8Array.from(atob(data.data.content), (c) => c.charCodeAt(0))], {
      type: data.data.mimeType,
    })
    const path = URL.createObjectURL(blob)
    show(path)
    return () => {
      URL.revokeObjectURL(path)
      show('')
    }
  }, [open, data.data])
  return (
    <div>
      <Button variant="outline" onClick={() => set(!open)}>
        {open ? 'Đóng' : 'Xem chứng từ'}
      </Button>{' '}
      {proof.fileName}
      {open && (
        <Result value={data}>
          {(v) =>
            url ? (
              v.mimeType === 'application/pdf' ? (
                <iframe title="Chứng từ" className="w-full h-96" src={url} />
              ) : (
                <img alt="Chứng từ" src={url} />
              )
            ) : (
              <p>Chưa thể hiển thị.</p>
            )
          }
        </Result>
      )}
    </div>
  )
}
export function PaymentDetail({ callback = false }: { callback?: boolean }) {
  const user = useUser(),
    cache = useQueryClient()
  const params = useParams()
  const [saved] = useState(() => {
    try {
      return JSON.parse(sessionStorage.getItem('checkout') || 'null') as {
        id: string
        user: string
        invoice: string
      } | null
    } catch {
      return null
    }
  })
  const id = callback
    ? saved?.user === user.id && typeof saved.id === 'string' && /^[\w-]+$/.test(saved.id)
      ? saved.id
      : undefined
    : params.id
  const data = useData<Payment>('/payments/' + id, !!id)
  const [action, set] = useState(''),
    [tries, count] = useState(0)
  const { data: p, refetch } = data
  const matches = p && p.id === id && (!callback || p.invoiceId === saved?.invoice)
  useEffect(() => {
    if (!callback || !matches) return
    if (p.status !== 'PENDING') {
      void cache.invalidateQueries({
        predicate: (q) => q.queryKey[0] === user.id && q.queryKey[1] !== '/payments/' + id,
      })
    } else if (tries < 4) {
      const timer = setTimeout(() => {
        count((n) => n + 1)
        void refetch()
      }, 3000)
      return () => clearTimeout(timer)
    }
  }, [callback, matches, p?.status, cache, user.id, id, tries, refetch])
  return (
    <>
      <Title name={callback ? 'Kết quả thanh toán' : 'Chi tiết giao dịch'}>
        {user.role === 'RESIDENT' && history}
      </Title>
      {!id ? (
        <p>Không tìm thấy phiên thanh toán. Vui lòng xem lịch sử.</p>
      ) : (
        <Result value={data}>
          {(v) =>
            !matches ? (
              <p>Giao dịch không khớp phiên thanh toán.</p>
            ) : (
              <section className="panel p-6 space-y-4 break-words">
                <h2>
                  {money(v.amount)} · {v.method} <Badge status={v.status} />
                </h2>
                <p>Mã giao dịch · {v.id}</p>
                <Link
                  className="text-primary"
                  to={(user.role === 'RESIDENT' ? '/me' : '/manage') + '/invoices/' + v.invoiceId}
                >
                  Hóa đơn · {v.invoiceId}
                </Link>
                <p>
                  Ngày tạo {date(v.createdAt)} · Ngày trả {date(v.paidAt)}
                </p>
                {v.status === 'PENDING' && (
                  <p>Chưa có xác nhận từ hệ thống. Rời Stripe vẫn có thể giữ chỗ khoản tiền này.</p>
                )}
                <Button variant="outline" disabled={data.isFetching} onClick={() => void refetch()}>
                  Kiểm tra lại
                </Button>
                {v.proof && <ProofView key={v.proof.id} proof={v.proof} />}
                {user.role === 'MANAGER' &&
                  v.method === 'MANUAL' &&
                  v.status === 'AWAITING_APPROVAL' && (
                    <div className="flex gap-3">
                      <Button onClick={() => set('approve')}>Duyệt</Button>
                      <Button variant="danger" onClick={() => set('reject')}>
                        Từ chối
                      </Button>
                      {action && (
                        <SaveForm
                          path={'/payments/' + id + '/' + action}
                          title={
                            (action === 'approve' ? 'Duyệt ' : 'Từ chối ') + money(v.amount) + '?'
                          }
                          transform={(d) => (action === 'approve' ? undefined : d)}
                          onClose={() => set('')}
                          submit="Xác nhận"
                        >
                          {action === 'reject' && (
                            <label className="col-span-full">
                              Lý do
                              <input className="control" name="reason" required pattern=".*\S.*" />
                            </label>
                          )}
                        </SaveForm>
                      )}
                    </div>
                  )}
              </section>
            )
          }
        </Result>
      )}
    </>
  )
}
