import { expect, it } from 'vitest'
import { csv } from '@/pages/manager/Reports'
import { overlaps } from '@/pages/manager/Fees'
import { validProof } from '@/features/payments/Payments'
import { payable, period } from '@/lib/finance'
import { preview } from '@/demo/preview'
import type { Invoice } from '@/lib/finance'
it('reads CSV including Vietnamese, BOM, quoted newlines and escaped quotes', () => {
  expect(csv('\uFEFFid,name\r\n1,"Căn, ""A""\n101"\r\n')).toEqual([
    ['id', 'name'],
    ['1', 'Căn, "A"\n101'],
  ])
  expect(csv('')).toEqual([])
})
it('uses inclusive rate intervals and first day of month', () => {
  const a = {
    id: '1',
    unitPrice: 5000,
    effectiveFrom: period('2026-01'),
    effectiveTo: '2026-01-31',
  }
  expect(overlaps([a], '2026-01-31', '')).toBe(true)
  expect(overlaps([a], '2026-02-01', '')).toBe(false)
  expect(overlaps([{ ...a, effectiveTo: undefined }], '2027-01-01', '')).toBe(true)
})
it('blocks unpaid drafts, cancelled, settled and unknown statuses', () => {
  for (const status of ['DRAFT', 'PAID', 'CANCELLED', 'OTHER'])
    expect(payable({ status, remainingAmount: 1 })).toBe(false)
  for (const status of ['ISSUED', 'PARTIALLY_PAID', 'OVERDUE']) {
    expect(payable({ status, remainingAmount: 0 })).toBe(false)
    expect(payable({ status, remainingAmount: 0.01 })).toBe(true)
  }
})
it('rejects invalid proof uploads', () => {
  expect(validProof(new File([], 'x', { type: 'image/png' }))).toBe(false)
  expect(validProof(new File(['x'], 'x', { type: 'text/html' }))).toBe(false)
  expect(validProof(new File(['x'], 'x', { type: 'application/pdf' }))).toBe(true)
  expect(validProof(new File([new ArrayBuffer(10485761)], 'x', { type: 'image/jpeg' }))).toBe(false)
})
it('reconciles A101 after approval', () => {
  const i = preview('/invoices/inv', 'GET', 'RESIDENT') as Invoice
  expect(i.items.reduce((sum, r) => sum + r.quantity * r.unitPrice, 0)).toBe(500000)
  expect(i.totalAmount - i.paidAmount).toBe(300000)
  expect(preview('/debts/summary', 'GET', 'MANAGER')).toMatchObject({
    totalOutstanding: i.remainingAmount,
  })
  expect(preview('/dashboard/resident', 'GET', 'RESIDENT')).toMatchObject({
    totalDue: i.remainingAmount,
  })
})
