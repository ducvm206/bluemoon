export const money = (n: number) => n.toLocaleString('vi-VN', { maximumFractionDigits: 2 }) + ' ₫'
export function today() {
  const d = new Date()
  return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 10)
}
export const period = (m: string) => m && m + '-01'
export const housing = { buildingId: '', apartmentId: '' }
export const states = ['DRAFT', 'ISSUED', 'PARTIALLY_PAID', 'OVERDUE', 'PAID', 'CANCELLED']
export type Invoice = {
  id: string
  apartmentNumber: string
  billingPeriod: string
  status: string
  issueDate: string
  dueDate: string
  subtotal: number
  discountAmount: number
  totalAmount: number
  paidAmount: number
  remainingAmount: number
  notes?: string
  items: { id: string; description: string; quantity: number; unitPrice: number; amount: number }[]
}
export const payable = (i: Pick<Invoice, 'status' | 'remainingAmount'>) =>
  ['ISSUED', 'PARTIALLY_PAID', 'OVERDUE'].includes(i.status) && i.remainingAmount > 0
export type Payment = {
  id: string
  invoiceId: string
  apartmentNumber?: string
  amount: number
  method: string
  status: string
  paidAt?: string
  createdAt: string
  proof?: { id: string; fileName: string }
}
