import { defineConfig } from '@playwright/test'
export default defineConfig({
  testDir: './e2e',
  workers: 1,
  use: { baseURL: 'http://localhost:5174', channel: process.env.BROWSER_CHANNEL },
  webServer: {
    command: 'npm run demo',
    url: 'http://localhost:5174',
    reuseExistingServer: true,
  },
})
