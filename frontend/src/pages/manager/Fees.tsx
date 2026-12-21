import { useState } from 'react'
import { Button, Result, Title, Table, ErrorText } from '@/components/ui'
import { Field, SaveForm } from '@/components/Forms'
import { CodeSearch, matchesCode } from '@/components/FinanceList'
import { Select } from '@/components/Collection'
import { useData, useAll } from '@/hooks/data'
import { date, query, labels } from '@/lib/format'
import { today, period, money, type Invoice } from '@/lib/finance'
import type { Page, Apartment, Building } from '@/types'
type Fee = {
  id: string
  name: string
  description?: string
  active: boolean
  calculationMethod: string
  unit: string
}
type Rate = { id: string; unitPrice: number; effectiveFrom: string; effectiveTo?: string }
type Reading = {
  id: string
  feeCategoryId: string
  previousReading: number
  currentReading: number
  consumption: number
  notes?: string
  recordedAt: string
  recordedBy?: string
}
export function Fees() {
  const fees = useData<Fee[]>('/fee-categories')
  const [search, find] = useState(''),
    [active, filter] = useState(''),
    [fee, select] = useState<Fee>(),
    [action, set] = useState('')
  function open(a: string, f?: Fee) {
    select(f)
    set(a)
  }
  const path = '/fee-categories' + (fee ? '/' + fee.id : '')
  return (
    <>
      <Title
        name="Loại phí"
        desc="Cố định theo căn hoặc theo diện tích với đơn vị m², m2. Phí thủ công không được tự động lập."
      >
        <Button onClick={() => open('edit')}>Thêm loại phí</Button>
      </Title>
      <section className="panel">
        <div className="filters">
          <input
            aria-label="Tên phí"
            className="control"
            placeholder="Tìm tên phí"
            onChange={(e) => find(e.target.value)}
          />
          <Select
            label="Tất cả loại phí"
            choices={['ACTIVE', 'INACTIVE']}
            value={active}
            change={filter}
          />
        </div>
        <Result value={fees}>
          {(list) => {
            const rows = list.filter(
              (f) =>
                f.name.toLowerCase().includes(search.trim().toLowerCase()) &&
                (!active || f.active === (active === 'ACTIVE')),
            )
            return (
              <Table
                heads={['Tên phí', 'Cách tính', 'Đơn vị', 'Trạng thái', 'Thao tác']}
                empty={!rows.length}
              >
                {rows.map((f) => (
                  <tr key={f.id}>
                    <td>
                      <b>{f.name}</b>
                      <p>{f.description}</p>
                    </td>
                    <td>{labels[f.calculationMethod]}</td>
                    <td>{f.unit}</td>
                    <td>{f.active ? 'Áp dụng' : 'Đã ngừng'}</td>
                    <td>
                      <div className="flex gap-2">
                        <Button variant="outline" onClick={() => open('rates', f)}>
                          Đơn giá
                        </Button>
                        <Button variant="outline" onClick={() => open('edit', f)}>
                          Sửa
                        </Button>
                        {f.active && (
                          <Button variant="outline" onClick={() => open('stop', f)}>
                            Ngừng
                          </Button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </Table>
            )
          }}
        </Result>
      </section>
      {action === 'edit' && (
        <SaveForm
          title={fee ? 'Sửa loại phí' : 'Thêm loại phí'}
          path={path}
          method={fee ? 'PUT' : 'POST'}
          onClose={() => set('')}
        >
          <Field name="name" label="Tên phí" limit={120} value={fee?.name} />
          <Field
            name="calculationMethod"
            label="Cách tính"
            choices={['FIXED', 'PER_UNIT', 'MANUAL']}
            value={fee?.calculationMethod}
          />
          <Field name="unit" label="Đơn vị" optional limit={30} value={fee?.unit} />
          <label>
            <input type="checkbox" name="active" defaultChecked={fee?.active ?? true} /> Áp dụng
          </label>
          <Field name="description" label="Mô tả" wide optional value={fee?.description} />
        </SaveForm>
      )}
      {action === 'stop' && (
        <SaveForm
          title="Ngừng áp dụng"
          method="DELETE"
          path={path}
          submit="Ngừng"
          onClose={() => set('')}
        >
          <p>Ngừng áp dụng {fee?.name}?</p>
        </SaveForm>
      )}
      {action === 'rates' && fee && <Rates key={fee.id} fee={fee} />}
    </>
  )
}
export function overlaps(rows: Rate[], from: string, to: string) {
  return rows.some(
    (r) => (!to || r.effectiveFrom <= to) && (!r.effectiveTo || r.effectiveTo >= from),
  )
}
function Rates({ fee }: { fee: Fee }) {
  const rates = useData<Rate[]>('/fee-rates?feeCategoryId=' + fee.id)
  const [open, show] = useState(false),
    [from, start] = useState(''),
    [to, end] = useState(''),
    [day, check] = useState(today())
  return (
    <section className="panel">
      <div className="filters">
        <b>Lịch sử giá · {fee.name}</b>
        <label>
          Ngày áp dụng
          <input
            className="control"
            type="date"
            value={day}
            onChange={(e) => check(e.target.value)}
          />
        </label>
        <Button
          disabled={!rates.data}
          onClick={() => {
            start('')
            end('')
            show(true)
          }}
        >
          Thêm đơn giá
        </Button>
      </div>
      <Result value={rates}>
        {(rows) => (
          <>
            {day && !overlaps(rows, day, day) && (
              <p className="p-4 text-amber-800">Chưa có giá cho ngày này.</p>
            )}
            <Table heads={['Đơn giá', 'Từ ngày', 'Đến ngày', 'Hiệu lực']} empty={!rows.length}>
              {rows.map((r) => (
                <tr key={r.id}>
                  <td>{money(r.unitPrice)}</td>
                  <td>{date(r.effectiveFrom)}</td>
                  <td>{date(r.effectiveTo)}</td>
                  <td>{day && overlaps([r], day, day) ? 'Áp dụng' : '—'}</td>
                </tr>
              ))}
            </Table>
            {open && (
              <SaveForm
                title={'Đơn giá · ' + fee.name}
                path={'/fee-categories/' + fee.id + '/rates'}
                onClose={() => show(false)}
                disabled={!!from && overlaps(rows, from, to)}
              >
                <Field label="Đơn giá (VND)" name="unitPrice" type="number" min={0} step={0.01} />
                <Field label="Từ ngày" name="effectiveFrom" type="date" onChange={start} />
                <Field
                  label="Đến ngày"
                  name="effectiveTo"
                  type="date"
                  optional
                  min={from}
                  onChange={end}
                />
                <p className="col-span-full">
                  {from && overlaps(rows, from, to)
                    ? 'Khoảng giá trùng với giá đã lưu.'
                    : 'Bỏ trống ngày cuối sẽ áp dụng vô thời hạn. Chưa hỗ trợ đóng khoảng giá đã lưu.'}
                </p>
              </SaveForm>
            )}
          </>
        )}
      </Result>
    </section>
  )
}
export function Readings() {
  const buildings = useAll<Building>('/buildings')
  const units = useAll<Apartment>('/apartments')
  const [buildingId, setBuilding] = useState(''),
    [search, find] = useState(''),
    [selected, pick] = useState(''),
    [month, choose] = useState(today().slice(0, 7))
  const rooms = (units.data ?? [])
    .filter(
      (a) => (!buildingId || a.buildingId === buildingId) && matchesCode(a.apartmentNumber, search),
    )
    .sort((a, b) => a.apartmentNumber.localeCompare(b.apartmentNumber, 'vi', { numeric: true }))
  const active = rooms.find((a) => a.id === selected) ?? rooms[0]
  return (
    <>
      <Title name="Chỉ số điện nước" desc="Chọn căn hộ để xem hoặc ghi chỉ số theo kỳ." />
      <section className="panel">
        <div className="filters">
          <Select
            label="Tất cả tòa nhà"
            choices={buildings.data?.map((b) => [b.id, b.name]) ?? []}
            value={buildingId}
            change={(id) => {
              setBuilding(id)
              pick('')
              find('')
            }}
          />
          <CodeSearch
            value={search}
            change={(s) => {
              find(s)
              pick('')
            }}
          />
          <label>
            Kỳ thu
            <input
              className="control"
              type="month"
              value={month}
              onChange={(e) => choose(e.target.value)}
            />
          </label>
        </div>
        <ErrorText error={buildings.error} />
        <Result value={units}>
          {() =>
            active ? (
              <div className="grid md:grid-cols-[12rem_minmax(0,1fr)]">
                <aside className="border-b md:border-r border-line">
                  <h2 className="px-4 py-3 font-bold">Căn hộ ({rooms.length})</h2>
                  <div className="flex overflow-auto md:flex-col md:max-h-[60vh] gap-1 p-2">
                    {rooms.map((a) => (
                      <button
                        key={a.id}
                        aria-pressed={active.id === a.id}
                        className="whitespace-nowrap text-left rounded-lg px-3 py-2 hover:bg-blue-50 aria-pressed:bg-blue-100 aria-pressed:text-primary"
                        onClick={() => pick(a.id)}
                      >
                        <b>{a.apartmentNumber}</b> · Tòa {a.buildingName}
                      </button>
                    ))}
                  </div>
                </aside>
                <div className="min-w-0">
                  <h2 className="px-4 pt-4 font-bold">
                    Căn {active.apartmentNumber} · Tòa {active.buildingName} · {month}
                  </h2>
                  {month ? (
                    <Meters
                      key={active.id + month}
                      apartmentId={active.id}
                      billingPeriod={period(month)}
                    />
                  ) : (
                    <p className="p-4">Chọn kỳ thu để xem chỉ số.</p>
                  )}
                </div>
              </div>
            ) : (
              <p className="p-5">Không tìm thấy căn hộ.</p>
            )
          }
        </Result>
      </section>
    </>
  )
}
function Meters({ apartmentId, billingPeriod }: { apartmentId: string; billingPeriod: string }) {
  const fees = useData<Fee[]>('/fee-categories')
  const data = useData<Reading[]>(query('/utility-readings', { apartmentId, billingPeriod }))
  const invoices = useData<Page<Invoice>>(
    query('/invoices', {
      apartmentId,
      fromPeriod: billingPeriod,
      toPeriod: billingPeriod,
      page: 0,
      size: 1,
    }),
  )
  const [item, edit] = useState<Reading | null>(),
    [min, lower] = useState(0)
  const locked = invoices.data?.totalElements !== 0
  return (
    <Result value={data}>
      {(rows) => {
        const choices = (fees.data ?? []).filter(
          (f) =>
            f.id === item?.feeCategoryId ||
            (f.active &&
              f.calculationMethod === 'PER_UNIT' &&
              !rows.some((r) => r.feeCategoryId === f.id)),
        )
        return (
          <>
            <ErrorText error={fees.error || invoices.error} />
            <div className="p-4">
              {!rows.length && <p className="mb-3 text-muted">Chưa có chỉ số trong kỳ này.</p>}
              {locked ? (
                invoices.data && 'Đã có hóa đơn, chỉ số đã khóa.'
              ) : (
                <Button
                  disabled={!choices.length}
                  onClick={() => {
                    lower(0)
                    edit(null)
                  }}
                >
                  Ghi chỉ số
                </Button>
              )}
            </div>
            <Table
              heads={['Loại phí', 'Đầu kỳ', 'Cuối kỳ', 'Tiêu thụ', 'Ngày ghi', 'Ghi chú', '']}
              empty={!rows.length}
            >
              {rows.map((r) => (
                <tr key={r.id}>
                  <td>
                    {fees.data?.find((f) => f.id === r.feeCategoryId)?.name ?? r.feeCategoryId}
                  </td>
                  <td>{r.previousReading}</td>
                  <td>{r.currentReading}</td>
                  <td>{r.consumption}</td>
                  <td title={r.recordedBy}>{date(r.recordedAt)}</td>
                  <td>{r.notes}</td>
                  <td>
                    <Button
                      disabled={locked}
                      onClick={() => {
                        lower(r.previousReading)
                        edit(r)
                      }}
                    >
                      Sửa
                    </Button>
                  </td>
                </tr>
              ))}
            </Table>
            {item !== undefined && !locked && (
              <SaveForm
                title="Chỉ số tiện ích"
                path={'/utility-readings' + (item ? '/' + item.id : '')}
                method={item ? 'PUT' : 'POST'}
                transform={(v) => ({ ...v, apartmentId, billingPeriod })}
                onClose={() => edit(undefined)}
              >
                <Field
                  name="feeCategoryId"
                  label="Loại phí"
                  wide
                  choices={choices.map((f) => [f.id, f.name])}
                  value={item?.feeCategoryId}
                />
                <Field
                  type="number"
                  name="previousReading"
                  label="Đầu kỳ"
                  min={0}
                  step={0.001}
                  value={item?.previousReading}
                  onChange={(v) => lower(+v)}
                />
                <Field
                  type="number"
                  name="currentReading"
                  label="Cuối kỳ"
                  min={min}
                  step={0.001}
                  value={item?.currentReading}
                />
                <Field name="notes" label="Ghi chú" wide optional value={item?.notes} />
              </SaveForm>
            )}
          </>
        )
      }}
    </Result>
  )
}
