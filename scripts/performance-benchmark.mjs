import { mkdir, writeFile } from 'node:fs/promises'
import { performance } from 'node:perf_hooks'
import { fileURLToPath } from 'node:url'
import path from 'node:path'

const API = process.env.API_URL || 'http://127.0.0.1:8088/api/v1'
const ES = process.env.ES_URL || 'http://127.0.0.1:9200'
const TOTAL_ARTICLES = 10000
const CONCURRENCY = 20
const REQUESTS_PER_CASE = 600
const LAW_ID = 'perf-law-2026'
const cookies = new Map()

function absorbCookies(response) {
  const headers = typeof response.headers.getSetCookie === 'function'
    ? response.headers.getSetCookie()
    : [response.headers.get('set-cookie') || '']
  for (const header of headers) {
    for (const match of header.matchAll(/(?:^|,\s*)([A-Za-z0-9_-]+)=([^;,]+)/g)) {
      cookies.set(match[1], match[2])
    }
  }
}

function cookieHeader() {
  return [...cookies].map(([key, value]) => `${key}=${value}`).join('; ')
}

async function authenticate() {
  const csrfResponse = await fetch(`${API}/auth/csrf`)
  absorbCookies(csrfResponse)
  const csrf = await csrfResponse.json()
  const login = await fetch(`${API}/auth/login`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Cookie: cookieHeader(),
      'X-XSRF-TOKEN': csrf.token,
    },
    body: JSON.stringify({ username: 'annotator', password: 'Annotator@123' }),
  })
  absorbCookies(login)
  if (!login.ok) throw new Error(`登录失败：HTTP ${login.status} ${await login.text()}`)
}

async function indexPerformanceData() {
  await fetch(`${ES}/legal-articles/_delete_by_query?refresh=true&conflicts=proceed`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ query: { term: { lawId: LAW_ID } } }),
  })
  for (let offset = 0; offset < TOTAL_ARTICLES; offset += 1000) {
    const lines = []
    for (let index = offset; index < Math.min(offset + 1000, TOTAL_ARTICLES); index += 1) {
      const id = `perf-article-${String(index + 1).padStart(5, '0')}`
      lines.push(JSON.stringify({ index: { _index: 'legal-articles', _id: id } }))
      lines.push(JSON.stringify({
        id,
        lawId: LAW_ID,
        lawTitle: '中华人民共和国数据安全测试法',
        issuingAuthority: '性能测试机关',
        articleNo: `第${index + 1}条`,
        heading: index % 5 === 0 ? '数据安全责任' : '一般规定',
        content: `第${index + 1}条 为保障数据安全，规范数据处理活动，相关责任主体应当落实分类分级保护、审计和应急处置措施。样本序号${index + 1}。`,
        orderIndex: index + 1,
      }))
    }
    const response = await fetch(`${ES}/_bulk`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-ndjson' },
      body: `${lines.join('\n')}\n`,
    })
    const result = await response.json()
    if (!response.ok || result.errors) throw new Error(`Elasticsearch bulk 失败：${JSON.stringify(result).slice(0, 500)}`)
  }
  await fetch(`${ES}/legal-articles/_refresh`, { method: 'POST' })
  const countResponse = await fetch(`${ES}/legal-articles/_count`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ query: { term: { lawId: LAW_ID } } }),
  })
  const count = await countResponse.json()
  if (count.count !== TOTAL_ARTICLES) throw new Error(`索引条数不符：${count.count}`)
  return count.count
}

function percentile(values, ratio) {
  const sorted = [...values].sort((a, b) => a - b)
  return sorted[Math.max(0, Math.ceil(sorted.length * ratio) - 1)]
}

async function runCase(name, url, requests = REQUESTS_PER_CASE) {
  const latencies = []
  const errors = []
  let next = 0
  const suiteStart = performance.now()
  async function worker() {
    while (true) {
      const index = next++
      if (index >= requests) return
      const start = performance.now()
      try {
        const response = await fetch(url, { headers: { Cookie: cookieHeader() } })
        await response.arrayBuffer()
        if (!response.ok) errors.push({ request: index + 1, status: response.status })
      } catch (error) {
        errors.push({ request: index + 1, message: error.message })
      } finally {
        latencies.push(performance.now() - start)
      }
    }
  }
  await Promise.all(Array.from({ length: CONCURRENCY }, worker))
  const durationMs = performance.now() - suiteStart
  return {
    name,
    requests,
    concurrency: CONCURRENCY,
    errors,
    p50Ms: Number(percentile(latencies, 0.5).toFixed(2)),
    p95Ms: Number(percentile(latencies, 0.95).toFixed(2)),
    p99Ms: Number(percentile(latencies, 0.99).toFixed(2)),
    maxMs: Number(Math.max(...latencies).toFixed(2)),
    throughputRps: Number((requests / (durationMs / 1000)).toFixed(2)),
    durationMs: Number(durationMs.toFixed(2)),
  }
}

async function main() {
  await authenticate()
  const indexedArticles = await indexPerformanceData()
  const search = await runCase('全文检索', `${API}/search?q=${encodeURIComponent('数据安全')}&lawId=${LAW_ID}&page=0&size=20`)
  const ordinaryApi = await runCase('普通API', `${API}/dashboard`)
  const result = {
    generatedAt: new Date().toISOString(),
    environment: {
      datasetArticles: TOTAL_ARTICLES,
      indexedArticles,
      concurrency: CONCURRENCY,
      application: API.replace('/api/v1', ''),
      runtime: process.version,
    },
    thresholds: { searchP95Ms: 1000, ordinaryApiP95Ms: 500, allowedErrors: 0 },
    cases: [search, ordinaryApi],
    passed: search.p95Ms <= 1000 && ordinaryApi.p95Ms <= 500 && search.errors.length === 0 && ordinaryApi.errors.length === 0,
  }
  const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
  const outputDir = path.join(root, 'docs', 'test-results')
  await mkdir(outputDir, { recursive: true })
  await writeFile(path.join(outputDir, 'performance.json'), `${JSON.stringify(result, null, 2)}\n`, 'utf8')
  console.log(JSON.stringify(result, null, 2))
  if (!result.passed) process.exitCode = 1
}

await main()
