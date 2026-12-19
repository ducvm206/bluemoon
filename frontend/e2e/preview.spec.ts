import { test, expect } from '@playwright/test'
for (const [role, urls] of [
  ['Quản trị viên', ['/admin/users', '/admin/users/m', '/manage/audit-logs']],
  [
    'Ban quản lý',
    [
      '/manage/buildings',
      '/manage/apartments',
      '/manage/residents',
      '/manage/maintenance',
      '/notifications',
      '/account',
    ],
  ],
  ['Cư dân', ['/me/apartment', '/me/maintenance', '/notifications', '/me/profile']],
] as const) {
  test('Preview · ' + role, async ({ page }) => {
    const errors: string[] = []
    page.on('pageerror', (e) => errors.push(e.message))
    page.on('request', (req) => {
      if (req.url().includes('/api/v1/')) errors.push(req.url())
    })
    await page.setViewportSize(
      role === 'Cư dân' ? { width: 390, height: 844 } : { width: 1366, height: 850 },
    )
    await page.goto('/')
    await page.getByRole('button', { name: role, exact: true }).click()
    await expect(page.getByRole('main').getByRole('heading').first()).toBeVisible()
    for (const path of urls) {
      await page.goto(path)
      await expect(page.getByRole('main').getByRole('heading').first()).toBeVisible()
      await expect(page.getByRole('status')).toHaveCount(0)
      await expect(page.getByRole('alert')).toHaveCount(0)
      await expect(page.getByRole('main')).not.toContainText('Không tìm thấy trang')
      expect(
        await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
        path,
      ).toBeTruthy()
    }
    for (const name of [
      'Tổng quan',
      'Loại phí',
      'Chỉ số điện nước',
      'Hóa đơn',
      'Thanh toán',
      'Công nợ',
      'Báo cáo',
    ]) {
      await expect(page.locator('nav').getByRole('link', { name, exact: true })).toHaveCount(0)
    }
    for (const path of [
      '/manage/dashboard',
      '/manage/fees',
      '/manage/readings',
      '/manage/invoices',
      '/manage/payments',
      '/manage/debts',
      '/manage/reports',
      '/me/dashboard',
      '/me/invoices/inv',
      '/me/invoices/inv/pay',
      '/me/payments',
      '/payments/success',
      '/payments/cancel',
    ]) {
      await page.goto(path)
      await expect(page.getByRole('heading', { name: '404', exact: true })).toBeVisible()
    }
    if (role !== 'Quản trị viên') {
      await page.goto('/admin/users')
      await expect(page.getByRole('heading', { name: '403' })).toBeVisible()
    }
    expect(errors).toEqual([])
  })
}
