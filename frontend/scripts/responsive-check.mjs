import { chromium } from 'playwright-core'
import { mkdir } from 'node:fs/promises'
import path from 'node:path'

const baseUrl = 'http://127.0.0.1:5173'
const apiUrl = 'http://127.0.0.1:8080/api'
const edgePath = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe'
const shotDir = path.resolve(process.cwd(), '../.tools/ui-checks')
const widths = [375, 768, 1440]

await mkdir(shotDir, { recursive: true })

const username = `ui_${Date.now().toString(36)}`
const password = 'ui_check_123'
const date = (value) => {
  const month = `${value.getMonth() + 1}`.padStart(2, '0')
  const day = `${value.getDate()}`.padStart(2, '0')
  return `${value.getFullYear()}-${month}-${day}`
}
const dateTime = (value) => `${date(value)} ${value.toTimeString().slice(0, 8)}`
const today = new Date()
const now = new Date()

const registerResponse = await fetch(`${apiUrl}/auth/register`, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ username, password }),
})
if (!registerResponse.ok) {
  throw new Error(`测试账号注册失败：${registerResponse.status}`)
}
const rawCookie = registerResponse.headers.get('set-cookie') ?? ''
const sessionCookie = rawCookie.split(';')[0]
if (!sessionCookie.startsWith('JSESSIONID=')) {
  throw new Error('未能获取登录会话 Cookie')
}

const seedPayload = {
  version: 1,
  exportedAt: dateTime(now),
  dimensions: [
    {
      id: 1,
      name: 'UI 检查',
      description: '响应式布局自检数据',
      color: '#2E6B5E',
      sortOrder: 0,
      createdAt: dateTime(now),
      updatedAt: dateTime(now),
      goals: [
        {
          id: 1,
          dimensionId: 1,
          title: '保持每日练习',
          description: '用于 UI 自检',
          startDate: date(new Date(today.getTime() - 14 * 86400000)),
          endDate: date(new Date(today.getTime() + 30 * 86400000)),
          closed: false,
          createdAt: dateTime(now),
          updatedAt: dateTime(now),
          measures: [
            {
              id: 1,
              goalId: 1,
              content: '完成一次练习',
              unit: '次',
              targetCount: 30,
              completedCount: 10,
              sortOrder: 0,
              createdAt: dateTime(now),
              updatedAt: dateTime(now),
            },
          ],
          reviews: [
            {
              id: 1,
              goalId: 1,
              content: '自检复盘记录',
              adjustment: '保持节奏',
              reviewDate: date(now),
              status: 'done',
              createdAt: dateTime(now),
              updatedAt: dateTime(now),
            },
          ],
        },
      ],
    },
  ],
}

const importResponse = await fetch(`${apiUrl}/import`, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json', Cookie: sessionCookie },
  body: JSON.stringify(seedPayload),
})
if (!importResponse.ok) {
  throw new Error(`自检数据写入失败：${importResponse.status}`)
}

const dimensionsResponse = await fetch(`${apiUrl}/dimensions`, {
  headers: { Cookie: sessionCookie },
})
const dimensionsPayload = await dimensionsResponse.json()
const dimension = dimensionsPayload.data[0]
const goalsResponse = await fetch(`${apiUrl}/dimensions/${dimension.id}/goals`, {
  headers: { Cookie: sessionCookie },
})
const goalsPayload = await goalsResponse.json()
const goal = goalsPayload.data[0]

const sessionValue = sessionCookie.split('=')[1]

const routes = [
  { name: 'dimensions', path: '/' },
  { name: 'dimension-detail', path: `/dimensions/${dimension.id}` },
  { name: 'goal-detail', path: `/goals/${goal.id}` },
]

const browser = await chromium.launch({
  executablePath: edgePath,
  headless: true,
})

const results = []

try {
  for (const width of widths) {
    const context = await browser.newContext({
      viewport: { width, height: width === 375 ? 900 : 1000 },
      deviceScaleFactor: 1,
    })
    await context.addCookies([
      {
        name: 'JSESSIONID',
        value: sessionValue,
        domain: '127.0.0.1',
        path: '/',
      },
    ])
    const page = await context.newPage()

    for (const route of routes) {
      await page.goto(`${baseUrl}${route.path}`, { waitUntil: 'networkidle' })
      if (route.name === 'dimensions') {
        await page.waitForSelector('.dimension-card')
      } else if (route.name === 'dimension-detail') {
        await page.waitForSelector('.goal-card')
      } else {
        await page.waitForSelector('.measure-row')
      }

      const metrics = await page.evaluate(() => {
        const root = document.documentElement
        const sidebar = document.querySelector('.app-sidebar')
        const grid = document.querySelector('.goal-content-grid')
        const floating = document.querySelector('.floating-action')
        const desktopAction = document.querySelector('.desktop-action')
        return {
          viewport: window.innerWidth,
          scrollWidth: Math.max(root.scrollWidth, document.body.scrollWidth),
          sidebarWidth: sidebar?.getBoundingClientRect().width ?? 0,
          sidebarHeight: sidebar?.getBoundingClientRect().height ?? 0,
          goalColumns: grid
            ? getComputedStyle(grid).gridTemplateColumns.split(' ').length
            : 0,
          floatingDisplay: floating ? getComputedStyle(floating).display : null,
          desktopActionDisplay: desktopAction
            ? getComputedStyle(desktopAction).display
            : null,
        }
      })

      if (metrics.scrollWidth > metrics.viewport + 1) {
        throw new Error(
          `${route.name} overflows at ${width}px: ${metrics.scrollWidth}px`,
        )
      }
      if (width >= 1024) {
        if (Math.abs(metrics.sidebarWidth - 240) > 2) {
          throw new Error(`Desktop sidebar width is ${metrics.sidebarWidth}px`)
        }
        if (route.name === 'goal-detail' && metrics.goalColumns !== 2) {
          throw new Error('Goal detail is not a two-column layout on desktop')
        }
        if (route.name === 'dimensions' && metrics.floatingDisplay !== 'none') {
          throw new Error('Floating action should be hidden on desktop')
        }
        if (
          route.name === 'dimensions' &&
          metrics.desktopActionDisplay === 'none'
        ) {
          throw new Error('Desktop primary action is hidden')
        }
      } else {
        if (metrics.floatingDisplay === 'none') {
          throw new Error(`Floating action is hidden at ${width}px`)
        }
        if (route.name === 'goal-detail' && metrics.goalColumns !== 1) {
          throw new Error('Goal detail should be one column on mobile/tablet')
        }
      }

      await page.screenshot({
        path: path.join(shotDir, `${width}-${route.name}.png`),
        fullPage: true,
      })
      results.push({ width, route: route.name, ...metrics })
    }

    if (width === 375) {
      await page.goto(`${baseUrl}/`, { waitUntil: 'networkidle' })
      await page.locator('.floating-action').click()
      await page.waitForSelector('.el-dialog.dialog-responsive')
      const dialog = await page.locator('.el-dialog.dialog-responsive').boundingBox()
      if (!dialog || Math.abs(dialog.width - width) > 2) {
        throw new Error('Mobile dialog is not full width')
      }
      await page.keyboard.press('Escape')

      await page.goto(`${baseUrl}/goals/${goal.id}`, { waitUntil: 'networkidle' })
      const activeCircle = page.locator('.circle-action:not(:disabled)').first()
      await activeCircle.click()
      await page.waitForSelector('.toast-undo')
      await page.locator('.toast-undo').click()
      await page.waitForTimeout(250)
    }

    await context.close()
  }

  console.log(JSON.stringify({ passed: true, widths, results }, null, 2))
} finally {
  await browser.close()
}
