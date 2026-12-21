import { Link } from 'react-router-dom'
import { useUser } from '@/app/session'
import { useData } from '@/hooks/data'
import { Title, Result, Empty } from '@/components/ui'
import { InvoiceRows } from '@/features/invoices/Invoices'
import { PaymentRows } from '@/features/payments/Payments'
import { money, type Invoice, type Payment } from '@/lib/finance'
import type { Apartment, Notice, Page } from '@/types'
type Manager = {
  apartmentCount: number
  occupiedApartmentCount: number
  residentCount: number
  monthlyRevenue: number
  totalOutstanding: number
  unpaidInvoiceCount: number
  monthlyCollectionRate: number
}
type Resident = {
  apartments: Apartment[]
  currentInvoices: Invoice[]
  totalDue: number
  unreadNotificationCount: number
}
function Metrics({ items }: { items: [string, string | number, string][] }) {
  return (
    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
      {items.map(([name, value, to]) => (
        <Link key={name} className="panel p-5 hover:border-primary" to={to}>
          <p className="text-muted mb-2">{name}</p>
          <strong className="text-2xl text-primary">{value}</strong>
        </Link>
      ))}
    </div>
  )
}
export function Dashboard() {
  const resident = useUser().role === 'RESIDENT'
  const stats = useData<Manager>('/dashboard/manager', !resident)
  const home = useData<Resident>('/dashboard/resident', resident)
  const recent = useData<Page<Payment>>('/payments/my-history?page=0&size=5', resident)
  const notices = useData<Page<Notice>>('/notifications?page=0&size=5', resident)
  return (
    <>
      <Title
        name="Tổng quan"
        desc={
          resident
            ? 'Tình hình thanh toán và thông báo của bạn'
            : 'Tất cả tòa nhà trong phạm vi quản lý'
        }
      />
      {resident ? (
        <>
          <Result value={home}>
            {(s) => (
              <>
                <Metrics
                  items={[
                    ['Còn phải trả', money(s.totalDue), '/me/invoices'],
                    [
                      'Căn hộ',
                      s.apartments.map((a) => a.apartmentNumber).join(', ') || '—',
                      '/me/apartment',
                    ],
                    ['Thông báo chưa đọc', s.unreadNotificationCount, '/notifications'],
                  ]}
                />
                <section className="panel">
                  <h2 className="p-5">Hóa đơn kỳ này</h2>
                  <InvoiceRows rows={s.currentInvoices} />
                </section>
              </>
            )}
          </Result>
          <section className="panel">
            <h2 className="p-5">Giao dịch gần đây</h2>
            <Result value={recent}>{(s) => <PaymentRows rows={s.items} />}</Result>
          </section>
          <section className="panel p-5">
            <h2>Thông báo mới</h2>
            <Result value={notices}>
              {(s) =>
                s.items.length ? (
                  s.items.map((n) => (
                    <Link className="block mt-3 text-primary" key={n.id} to="/notifications">
                      {n.title}
                    </Link>
                  ))
                ) : (
                  <Empty />
                )
              }
            </Result>
          </section>
        </>
      ) : (
        <Result value={stats}>
          {(s) => (
            <Metrics
              items={[
                ['Doanh thu tháng', money(s.monthlyRevenue), '/manage/reports'],
                ['Tỷ lệ thu tháng', s.monthlyCollectionRate + '%', '/manage/reports'],
                ['Tổng công nợ', money(s.totalOutstanding), '/manage/debts'],
                ['Hóa đơn chưa tất toán', s.unpaidInvoiceCount, '/manage/debts'],
                ['Tổng căn hộ', s.apartmentCount, '/manage/apartments'],
                ['Căn đang ở', s.occupiedApartmentCount, '/manage/apartments'],
                ['Cư dân', s.residentCount, '/manage/residents'],
              ]}
            />
          )}
        </Result>
      )}
    </>
  )
}
