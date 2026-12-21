import { CodeSearch, FinanceList, type Tick } from '@/components/FinanceList'
import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { useUser } from '@/app/session'
import { useData } from '@/hooks/data'
import { Badge, Button, Result, Table, Title } from '@/components/ui'
import { Collection, HousingFilter, Select, aptOptions } from '@/components/Collection'
import { Field, SaveForm } from '@/components/Forms'
import { date, query } from '@/lib/format'
import { housing, money, period, payable, states, today, type Invoice } from '@/lib/finance'
import type { Apartment } from '@/types'

export function InvoiceRows({ rows, tick }: { rows: Invoice[]; tick?: Tick }) {
  const root = useUser().role === 'RESIDENT' ? '/me' : '/manage'
  return (
    <Table
      heads={[
        ...(tick ? ['Chọn'] : []),
        'Căn • Kỳ',
        'Hạn trả',
        'Tổng tiền',
        'Đã trả',
        'Còn lại',
        'Trạng thái',
        '',
      ]}
      empty={!rows.length}
    >
      {rows.map((i) => (
        <tr key={i.id}>
          {tick && <td>{tick(i)}</td>}
          <td>
            <b>{i.apartmentNumber}</b> · {i.billingPeriod.slice(0, 7)}
          </td>
          <td>{date(i.dueDate)}</td>
          <td>{money(i.totalAmount)}</td>
          <td>{money(i.paidAmount)}</td>
          <td>
            <b>{money(i.remainingAmount)}</b>
          </td>
          <td>
            <Badge status={i.status} />
          </td>
          <td>
            <Link className="text-primary font-bold" to={root + '/invoices/' + i.id}>
              Chi tiết
            </Link>
          </td>
        </tr>
      ))}
    </Table>
  )
}
export function Invoices({ debts = false }: { debts?: boolean }) {
  const resident = useUser().role === 'RESIDENT'
  const [search, find] = useState('')
  const [target, set] = useState(housing),
    [status, filter] = useState(''),
    [from, start] = useState(''),
    [to, end] = useState('')
  const summary = useData<{ outstandingInvoiceCount: number; totalOutstanding: number }>(
    query('/debts/summary', target),
    debts,
  )
  const units = useData<{ apartments: Apartment[] }>('/dashboard/resident', resident)
  const invalid = !debts && from && to && from > to
  return (
    <>
      <Title
        name={debts ? 'Công nợ' : 'Hóa đơn'}
        desc={
          debts
            ? 'Nợ hiện tại theo tòa và căn hộ. Tổng bao gồm mọi trạng thái và mọi kỳ.'
            : undefined
        }
      >
        {!resident && !debts && (
          <Link className="font-bold text-primary" to="/manage/invoices/new">
            + Lập hóa đơn
          </Link>
        )}
      </Title>
      <section className="panel">
        <div className="filters">
          {resident ? (
            <Select
              label="Tất cả căn hộ"
              value={target.apartmentId}
              change={(apartmentId) => set({ ...housing, apartmentId })}
              choices={aptOptions(units.data?.apartments)}
            />
          ) : (
            <>
              <HousingFilter value={target} change={set} />
              <CodeSearch value={search} change={find} />
            </>
          )}
          <Select
            label="Tất cả trạng thái"
            choices={debts ? states.slice(1, 4) : states}
            value={status}
            change={filter}
          />
          {!debts && (
            <>
              <label>
                Từ kỳ
                <input className="control" type="month" onChange={(e) => start(e.target.value)} />
              </label>
              <label>
                Đến kỳ
                <input className="control" type="month" onChange={(e) => end(e.target.value)} />
              </label>
            </>
          )}
        </div>
        {debts && !search.trim() && (
          <Result value={summary}>
            {(s) => (
              <p className="p-5 font-bold">
                {s.outstandingInvoiceCount} hóa đơn còn nợ · {money(s.totalOutstanding)}
              </p>
            )}
          </Result>
        )}
        {invalid ? (
          <p role="alert">Kỳ kết thúc phải từ kỳ bắt đầu.</p>
        ) : !resident ? (
          <FinanceList<Invoice>
            path={query(debts ? '/debts' : '/invoices', {
              ...target,
              status,
              ...(debts ? {} : { fromPeriod: period(from), toPeriod: period(to) }),
            })}
            search={search}
            action={debts ? undefined : 'issue'}
            summary={
              debts && search.trim()
                ? (rows) => (
                    <p className="p-5 font-bold">
                      {rows.length} hóa đơn còn nợ ·{' '}
                      {money(rows.reduce((sum, i) => sum + i.remainingAmount, 0))}
                    </p>
                  )
                : undefined
            }
          >
            {(rows, tick) => <InvoiceRows rows={rows} tick={tick} />}
          </FinanceList>
        ) : (
          <Collection<Invoice>
            path={debts ? '/debts' : '/invoices'}
            params={{
              ...target,
              status,
              ...(debts ? {} : { fromPeriod: period(from), toPeriod: period(to) }),
            }}
          >
            {(rows) => <InvoiceRows rows={rows} />}
          </Collection>
        )}
      </section>
    </>
  )
}
type Batch = { generatedCount: number; invoices: Invoice[] }
export function Generate() {
  const [search, find] = useState('')
  const [target, set] = useState(housing),
    [month, choose] = useState(today().slice(0, 7)),
    [open, show] = useState(false),
    [batch, result] = useState<Batch>()
  const go = useNavigate()
  const { apartmentId, buildingId } = target
  return (
    <>
      <Title
        name="Lập hóa đơn"
        desc="Chọn một căn hoặc chọn tòa và để tất cả căn hộ để lập hàng loạt. Căn đã lập sẽ được bỏ qua khi lập theo tòa."
      />
      <section className="panel">
        <div className="filters">
          <HousingFilter value={target} change={set} search={search} onSearch={find} />
          <label>
            Kỳ thu
            <input
              className="control"
              type="month"
              value={month}
              onChange={(e) => choose(e.target.value)}
            />
          </label>
          <Button
            disabled={!month || !(apartmentId || (buildingId && !search.trim()))}
            onClick={() => show(true)}
          >
            Tạo bản nháp
          </Button>
        </div>
      </section>
      {open && (
        <SaveForm<Batch | Invoice>
          title={'Xác nhận lập theo ' + (apartmentId ? 'căn' : 'toàn tòa') + ' · ' + month}
          path={apartmentId ? '/invoices' : '/invoices/generate'}
          transform={() => ({
            billingPeriod: period(month),
            ...(apartmentId ? { apartmentId } : { buildingId }),
          })}
          onClose={() => show(false)}
          onSuccess={(v) => ('id' in v ? go('/manage/invoices/' + v.id) : result(v))}
          submit="Xác nhận tạo"
        >
          <p className="col-span-full">
            Lưu nháp sẽ khóa sửa chỉ số của căn trong kỳ. Hãy kiểm tra đơn giá và chỉ số trước khi
            tiếp tục.
          </p>
        </SaveForm>
      )}
      {batch && (
        <section className="panel">
          <h2 className="p-5">Đã tạo {batch.generatedCount} hóa đơn</h2>
          <InvoiceRows rows={batch.invoices} />
        </section>
      )}
    </>
  )
}
export function Detail() {
  const { id } = useParams(),
    resident = useUser().role === 'RESIDENT'
  const invoice = useData<Invoice>('/invoices/' + id)
  const [action, set] = useState(''),
    [subtotal, update] = useState<number>()
  return (
    <Result value={invoice}>
      {(i) => (
        <>
          <Title
            name={'Hóa đơn ' + i.apartmentNumber + ' · ' + i.billingPeriod.slice(0, 7)}
            desc={'Ngày lập ' + date(i.issueDate) + ' · Hạn trả ' + date(i.dueDate)}
          >
            <Badge status={i.status} />
          </Title>
          <section className="panel">
            <p className="p-5 break-all">Mã hóa đơn · {i.id}</p>
            <Table
              heads={['Khoản phí', 'Số lượng', 'Đơn giá', 'Thành tiền']}
              empty={!i.items.length}
            >
              {i.items.map((x) => (
                <tr key={x.id}>
                  <td>{x.description}</td>
                  <td>{x.quantity}</td>
                  <td>{money(x.unitPrice)}</td>
                  <td>{money(x.amount)}</td>
                </tr>
              ))}
            </Table>
            <div className="p-5 space-y-2 ml-auto max-w-md">
              {['Tạm tính', 'Giảm trừ', 'Tổng tiền', 'Đã trả', 'Còn lại'].map((label, n) => (
                <div className="flex justify-between" key={label}>
                  {label}
                  <b>
                    {money(
                      [
                        i.subtotal,
                        i.discountAmount,
                        i.totalAmount,
                        i.paidAmount,
                        i.remainingAmount,
                      ][n],
                    )}
                  </b>
                </div>
              ))}
              {i.notes && <p>{i.notes}</p>}
            </div>
          </section>
          <div className="flex gap-4 flex-wrap">
            {resident ? (
              payable(i) && (
                <Link className="text-primary font-bold" to="pay">
                  Thanh toán
                </Link>
              )
            ) : (
              <>
                <Link to={'/manage/payments?invoiceId=' + i.id}>Giao dịch</Link>
                {i.status === 'DRAFT' && (
                  <>
                    <Button
                      variant="outline"
                      onClick={() => {
                        update(i.subtotal)
                        set('adjust')
                      }}
                    >
                      Điều chỉnh
                    </Button>
                    <Button onClick={() => set('issue')}>Phát hành</Button>
                  </>
                )}
              </>
            )}
          </div>
          {action && i.status === 'DRAFT' && (
            <SaveForm
              title={action === 'issue' ? 'Phát hành hóa đơn' : 'Điều chỉnh hóa đơn'}
              path={'/invoices/' + id + '/' + action}
              method={action === 'issue' ? 'POST' : 'PATCH'}
              transform={(v) => (action === 'issue' ? undefined : v)}
              onClose={() => set('')}
              submit="Xác nhận"
            >
              {action === 'issue' ? (
                <p className="col-span-full">
                  Phát hành {money(i.totalAmount)} cho {i.apartmentNumber}? Sau đó không thể chỉnh
                  sửa.
                </p>
              ) : (
                <>
                  <Field
                    name="subtotal"
                    label="Tạm tính"
                    type="number"
                    min={0}
                    step={0.01}
                    value={i.subtotal}
                    onChange={(v) => update(+v)}
                  />
                  <Field
                    name="discountAmount"
                    label="Giảm trừ"
                    type="number"
                    min={0}
                    max={subtotal}
                    step={0.01}
                    value={i.discountAmount}
                  />
                  <Field name="reason" label="Lý do" wide />
                  <Field name="notes" label="Ghi chú" value={i.notes} optional wide />
                  <p className="col-span-full">Các dòng phí gốc được giữ nguyên.</p>
                </>
              )}
            </SaveForm>
          )}
        </>
      )}
    </Result>
  )
}
