import { test, expect } from '@playwright/test'

test('annotator can sign in and reach dashboard', async ({ page }) => {
  await page.goto('/login')
  await page.getByLabel('用户名').fill('annotator')
  await page.getByLabel('密码').fill('Annotator@123')
  const loginResponse = page.waitForResponse((response) => response.url().endsWith('/api/v1/auth/login'))
  await page.getByRole('button', { name: '登录' }).click()
  expect((await loginResponse).status()).toBe(200)
  await expect(page).toHaveURL(/dashboard/)
  await expect(page.getByRole('heading', { name: '工作台' })).toBeVisible()
  await expect(page.getByText('法律文档')).toBeVisible()
})

test('mobile login does not overflow the viewport', async ({ page }) => {
  await page.goto('/login')
  const metrics = await page.evaluate(() => ({ scrollWidth: document.documentElement.scrollWidth, innerWidth: window.innerWidth }))
  expect(metrics.scrollWidth).toBeLessThanOrEqual(metrics.innerWidth)
})
