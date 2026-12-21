import { CodeSearch, matchesCode } from '@/components/FinanceList'
import { useState } from 'react'
import { useAll, useData } from '@/hooks/data'
import { useUser } from '@/app/session'
import { query, labels } from '@/lib/format'
import { today, money } from '@/lib/finance'
import { Button, Title, Table, Empty, Result, ErrorText } from '@/components/ui'
import type { Building } from '@/types'
type Report = { content: string; fileName: string; contentType: string }
export function csv(source: string) {
  const rows: string[][] = []
  let row: string[] = [],
    field = '',
    quoted = false
  const s = source.replace(/^\uFEFF/, '')
  for (let i = 0; i < s.length; i++) {
    const c = s[i]
    if (c === '"') {
      if (quoted && s[i + 1] === '"') {
        field += '"'
        i++
      } else quoted = !quoted
    } else if (!quoted && c === ',') {
      row.push(field)
      field = ''
    } else if (!quoted && (c === '\n' || c === '\r')) {
      if (row.length || field) rows.push([...row, field])
      row = []
      field = ''
    } else field += c
  }
  if (row.length || field) rows.push([...row, field])
  return rows
}
function download(r: Report) {
  const a = document.createElement('a')
  a.href = URL.createObjectURL(new Blob([r.content], { type: r.contentType }))
  a.download = r.fileName
  a.click()
  setTimeout(() => URL.revokeObjectURL(a.href), 1000)
}
const titles: Record<string, string> = {
  payment_id: 'Giao dịch',
  invoice_id: 'Hóa đơn',
  building_id: 'Tòa',
  apartment: 'Căn',
  paid_at: 'Ngày trả',
  amount: 'Số tiền',
  currency: 'Tiền tệ',
  billing_period: 'Kỳ',
  total_amount: 'Tổng tiền',
  paid_amount: 'Đã trả',
  remaining_amount: 'Còn nợ',
  status: 'Trạng thái',
  due_date: 'Hạn trả',
  as_of_date: 'Ngày chọn',
}
export function filterReport(content: string, search: string) {
  if (!search.trim()) return content
  const [heads = [], ...rows] = csv(content)
  const index = heads.indexOf('apartment')
  return [heads, ...rows.filter((row) => matchesCode(row[index], search))]
    .map((row) => row.map((field) => '"' + field.replaceAll('"', '""') + '"').join(','))
    .join('\r\n')
}
function Preview({ report, kind }: { report: Report; kind: string }) {
  const [heads = [], ...rows] = csv(report.content)
  const metric =
    kind === 'debts' ? 'remaining_amount' : kind === 'collection' ? 'paid_amount' : 'amount'
  const index = heads.indexOf(metric)
  const values = rows.map((r) => Number(r[index]) || 0)
  const max = values.reduce((a, b) => Math.max(a, b), 1)
  return (
    <>
      <div className="filters">
        <Button onClick={() => download(report)}>Tải CSV</Button>
        <b>{rows.length} dòng</b>
      </div>
      {!rows.length ? (
        <Empty />
      ) : (
        <>
          <div className="p-5 max-h-72 overflow-auto">
            <h2>{titles[metric]} theo từng dòng báo cáo</h2>
            {rows.map((r, n) => (
              <div className="flex items-center gap-3 my-2 text-sm" key={n}>
                <span>{r[heads.indexOf('apartment')]}</span>
                <div className="flex-1">
                  <div
                    className="bg-primary h-3 rounded"
                    style={{ width: (100 * values[n]) / max + '%' }}
                  />
                </div>
                {money(values[n])}
              </div>
            ))}
          </div>
          <Table heads={heads.map((h) => titles[h] ?? h)}>
            {rows.map((r, n) => (
              <tr key={n}>
                {r.map((v, j) => (
                  <td key={j}>{heads[j] === 'status' ? (labels[v] ?? v) : v}</td>
                ))}
              </tr>
            ))}
          </Table>
        </>
      )}
    </>
  )
}
export function Reports() {
  const [search, find] = useState('')
  const buildings = useAll<Building>('/buildings')
  const manager = useUser().role === 'MANAGER'
  const [buildingId, set] = useState(''),
    [kind, choose] = useState('revenue'),
    [from, start] = useState(today().slice(0, 8) + '01'),
    [to, end] = useState(today())
  const debts = kind === 'debts'
  const valid = !!((!manager || buildingId) && to && (debts || (from && from <= to)))
  const report = useData<Report>(
    query('/reports/' + kind, { buildingId, ...(debts ? { asOfDate: to } : { from, to }) }),
    valid,
  )
  return (
    <>
      <Title
        name="Báo cáo"
        desc={
          debts
            ? 'Nợ hiện còn có hạn trả đến hết ngày chọn.'
            : kind === 'collection'
              ? 'Theo ngày phát hành hóa đơn và số tiền đã trả hiện tại.'
              : 'Giao dịch thành công theo ngày trả (UTC).'
        }
      />
      <section className="panel">
        <div className="filters">
          <select
            className="control"
            aria-label="Báo cáo"
            value={kind}
            onChange={(e) => choose(e.target.value)}
          >
            <option value="revenue">Doanh thu</option>
            <option value="collection">Tình hình thu</option>
            <option value="debts">Công nợ</option>
          </select>
          <select
            className="control"
            aria-label="Tòa nhà"
            value={buildingId}
            onChange={(e) => set(e.target.value)}
          >
            <option value="">{manager ? 'Chọn tòa nhà' : 'Tất cả tòa nhà'}</option>
            {buildings.data?.map((b) => (
              <option key={b.id} value={b.id}>
                {b.name}
              </option>
            ))}
          </select>
          <CodeSearch value={search} change={find} />
          {!debts && (
            <label>
              Từ ngày
              <input
                className="control"
                type="date"
                value={from}
                onChange={(e) => start(e.target.value)}
              />
            </label>
          )}
          <label>
            Đến ngày
            <input
              className="control"
              type="date"
              value={to}
              onChange={(e) => end(e.target.value)}
            />
          </label>
        </div>
        <ErrorText error={buildings.error} />
        {valid ? (
          <Result value={report}>
            {(r) => (
              <Preview report={{ ...r, content: filterReport(r.content, search) }} kind={kind} />
            )}
          </Result>
        ) : (
          <Empty>
            {manager && !buildingId ? 'Chọn tòa nhà để xem báo cáo.' : 'Chọn khoảng ngày hợp lệ.'}
          </Empty>
        )}
      </section>
    </>
  )
}
