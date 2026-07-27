import { mkdir } from 'node:fs/promises'
import { createRequire } from 'node:module'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const scriptDir = path.dirname(fileURLToPath(import.meta.url))
const root = path.resolve(scriptDir, '..')
const require = createRequire(path.join(root, 'frontend', 'package.json'))
const { chromium } = require('@playwright/test')
const output = path.join(root, 'docs', 'assets', 'screenshots')
const baseURL = process.env.E2E_BASE_URL || 'http://127.0.0.1:8088'
await mkdir(output, { recursive: true })

const browser = await chromium.launch({ headless: true })

async function login(page) {
  await page.goto(`${baseURL}/login`)
  await page.getByLabel('用户名').fill('annotator')
  await page.getByLabel('密码').fill('Annotator@123')
  const response = page.waitForResponse((item) => item.url().endsWith('/api/v1/auth/login'))
  await page.getByRole('button', { name: '登录' }).click()
  if ((await response).status() !== 200) throw new Error('Demo login failed')
  await page.waitForURL('**/dashboard')
}

async function assertNoHorizontalOverflow(page, label) {
  const metrics = await page.evaluate(() => ({
    clientWidth: document.documentElement.clientWidth,
    scrollWidth: document.documentElement.scrollWidth,
  }))
  if (metrics.scrollWidth > metrics.clientWidth) {
    throw new Error(`${label} overflows horizontally: ${JSON.stringify(metrics)}`)
  }
}

const desktop = await browser.newContext({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 1 })
const desktopPage = await desktop.newPage()
await login(desktopPage)
await desktopPage.waitForTimeout(700)
await assertNoHorizontalOverflow(desktopPage, 'desktop dashboard')
await desktopPage.screenshot({ path: path.join(output, 'dashboard-desktop.png'), fullPage: true })
await desktopPage.goto(`${baseURL}/tasks`)
await desktopPage.getByRole('button', { name: '进入标注' }).click()
await desktopPage.waitForURL('**/workbench')
await desktopPage.waitForTimeout(500)
await assertNoHorizontalOverflow(desktopPage, 'desktop workbench')
await desktopPage.screenshot({ path: path.join(output, 'workbench-desktop.png'), fullPage: true })
await desktop.close()

const mobile = await browser.newContext({ viewport: { width: 390, height: 844 }, deviceScaleFactor: 1 })
const mobilePage = await mobile.newPage()
await login(mobilePage)
await mobilePage.waitForTimeout(700)
await assertNoHorizontalOverflow(mobilePage, 'mobile dashboard')
await mobilePage.screenshot({ path: path.join(output, 'dashboard-mobile.png'), fullPage: true })
await mobile.close()

await browser.close()
console.log(`Screenshots written to ${output}`)
