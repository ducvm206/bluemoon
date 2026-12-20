import { test, expect } from '@playwright/test'
for (const [role, urls] of [
  ['Quản trị viên', ['/admin/users', '/admin/users/m', '/manage/audit-logs']],
  [
    'Ban quản lý',
    [
      '/manage/buildings',
      '/manage/dashboard',
      '/manage/fees',
      '/manage/readings',
      '/manage/invoices',
      '/manage/invoices/new',
      '/manage/invoices/inv',
      '/manage/payments',
      '/manage/payments/pay',
      '/manage/debts',
      '/manage/reports',
      '/manage/apartments',
      '/manage/residents',
      '/manage/maintenance',
      '/notifications',
      '/account',
    ],
  ],
  [
    'Cư dân',
    [
      '/me/apartment',
      '/me/dashboard',
      '/me/invoices',
      '/me/invoices/inv',
      '/me/invoices/inv/pay',
      '/me/payments',
      '/me/payments/pay',
      '/payments/success',
      '/payments/cancel',
      '/me/maintenance',
      '/notifications',
      '/me/profile',
    ],
  ],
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
    if (role === 'Cư dân') await page.getByRole('button', { name: 'Menu' }).click()
    await expect(page.locator('nav').getByRole('link', { name: 'Tổng quan' })).toBeVisible()
    if (role === 'Ban quản lý') {
      await page.goto('/manage/reports')
      await page.getByLabel('Tòa nhà').selectOption('b')
      await expect(page.getByRole('table')).toContainText('200000')
      await page.getByLabel('Báo cáo').selectOption('collection')
      await expect(page.getByRole('table')).toContainText('300000')
      await page.getByLabel('Báo cáo').selectOption('debts')
      await page.getByLabel('Đến ngày').fill('2099-12-31')
      await expect(page.getByRole('table')).toContainText('300000')
      const download = page.waitForEvent('download')
      await page.getByRole('button', { name: 'Tải CSV' }).click()
      expect((await download).suggestedFilename()).toBe('debts.csv')
    }
    if (role !== 'Quản trị viên') {
      await page.goto('/admin/users')
      await expect(page.getByRole('heading', { name: '403' })).toBeVisible()
    }
    expect(errors).toEqual([])
  })
}
