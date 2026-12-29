// The front door: serves the built app, and shares API requests between backend servers.
// A server that stops answering is skipped until its health check passes again.
import { createHash } from 'node:crypto'
import { createReadStream, existsSync, readFileSync, statSync } from 'node:fs'
import http from 'node:http'
import { extname, join, normalize, sep } from 'node:path'
import { fileURLToPath } from 'node:url'

const PORT = Number(process.env.PORT ?? 8100)
const APP = fileURLToPath(new URL('../frontend/dist', import.meta.url))
const servers = (process.env.BACKENDS ?? '127.0.0.1:8081,127.0.0.1:8083').split(',').map((address) => {
  const [host, port] = address.trim().split(':')
  return { host, port: Number(port), healthy: false, active: 0 }
})
const LARGEST_BODY = 64 * 1024 // the same as the backend allows
const CHECK_EVERY = 3000
const TIMEOUT = 130_000 // a little longer than the slowest report
const agent = new http.Agent({ keepAlive: true, maxSockets: 100 })

const types = { '.html': 'text/html; charset=utf-8', '.js': 'text/javascript', '.css': 'text/css', '.svg': 'image/svg+xml', '.woff2': 'font/woff2', '.png': 'image/png', '.webp': 'image/webp', '.json': 'application/json' }
const protection = {
  'Content-Security-Policy': "default-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; font-src 'self' data:; object-src 'none'; base-uri 'none'; form-action 'self'; frame-ancestors 'none'",
  'X-Content-Type-Options': 'nosniff',
  'X-Frame-Options': 'DENY',
  'Referrer-Policy': 'no-referrer',
  'Permissions-Policy': 'camera=(), geolocation=(), microphone=()',
}

function setHealth(server, healthy) {
  if (server.healthy !== healthy) console.log(`${server.host}:${server.port} is ${healthy ? 'up' : 'down'}`)
  server.healthy = healthy
}

function check(server) {
  const request = http.get({ host: server.host, port: server.port, path: '/actuator/health/readiness', timeout: 2000 }, (response) => {
    response.resume()
    setHealth(server, response.statusCode === 200)
  })
  request.on('timeout', () => request.destroy())
  request.on('error', () => setHealth(server, false))
}

function refuse(response, status, message) {
  if (response.headersSent) return response.destroy()
  response.writeHead(status, { ...protection, 'Content-Type': 'application/json; charset=utf-8', 'Retry-After': '5' })
  response.end(JSON.stringify({ message, errors: {} }))
}

// The whole request is read first, so it can go to another server if the first can't be reached.
async function readBody(request) {
  const parts = []
  let size = 0
  for await (const part of request) {
    size += part.length
    if (size > LARGEST_BODY) return null
    parts.push(part)
  }
  return Buffer.concat(parts)
}

function forward(request, response, body, tried = new Set()) {
  // Whichever healthy server has the least to do.
  const server = servers.filter((item) => item.healthy && !tried.has(item)).sort((a, b) => a.active - b.active || a.last - b.last)[0]
  if (!server) return refuse(response, 503, 'The server is busy. Try again in a moment.')
  tried.add(server)
  server.last = performance.now()
  server.active += 1

  const headers = { ...request.headers, 'x-forwarded-for': request.socket.remoteAddress, 'content-length': String(body.length) }
  for (const name of ['connection', 'transfer-encoding', 'x-forwarded-proto', 'x-forwarded-host', 'forwarded']) delete headers[name]
  if (body.length === 0 && request.method === 'GET') delete headers['content-length']

  let answered = false
  const upstream = http.request({ host: server.host, port: server.port, method: request.method, path: request.url, headers, agent, timeout: TIMEOUT }, (answer) => {
    answered = true
    const { connection, 'keep-alive': _, ...rest } = answer.headers
    response.writeHead(answer.statusCode, rest)
    answer.pipe(response)
    answer.on('error', () => response.destroy())
  })
  upstream.on('close', () => { server.active -= 1 })
  upstream.on('timeout', () => upstream.destroy(new Error('timeout')))
  upstream.on('error', (error) => {
    if (response.destroyed || answered) return response.destroy()
    const unreachable = error.code === 'ECONNREFUSED'
    if (unreachable) setHealth(server, false)
    // A change that may already have been saved is never sent twice.
    if (unreachable || (request.method === 'GET' && error.message !== 'timeout')) forward(request, response, body, tried)
    else refuse(response, 502, 'The server stopped answering. Check whether your change was saved before trying again.')
  })
  response.on('close', () => { if (!response.writableEnded) upstream.destroy() })
  upstream.end(body)
}

function serveApp(request, response) {
  if (request.method !== 'GET' && request.method !== 'HEAD') return refuse(response, 405, 'That isn’t allowed here.')
  let path
  try {
    path = normalize(decodeURIComponent(new URL(request.url, 'http://app').pathname))
  } catch {
    return refuse(response, 400, 'That address isn’t right.')
  }
  let file = join(APP, path)
  if (!file.startsWith(APP + sep) || !existsSync(file) || !statSync(file).isFile()) file = join(APP, 'index.html')
  if (!existsSync(file)) return refuse(response, 503, 'Build the app first: run npm run build in the frontend folder.')
  if (extname(file) === '.html') {
    const page = readFileSync(file, 'utf8')
    // The page's own inline script (it sets the theme) is allowed by its fingerprint, and no other.
    const scripts = [...page.matchAll(/<script>([\s\S]*?)<\/script>/g)].map(([, code]) => `'sha256-${createHash('sha256').update(code).digest('base64')}'`)
    const policy = `${protection['Content-Security-Policy']}; script-src 'self' ${scripts.join(' ')}`
    response.writeHead(200, { ...protection, 'Content-Security-Policy': policy, 'Content-Type': types['.html'], 'Cache-Control': 'no-cache' })
    return response.end(request.method === 'HEAD' ? undefined : page)
  }
  // Built files have a new name whenever they change, so they can be kept for good.
  const lasting = file.startsWith(join(APP, 'assets') + sep)
  response.writeHead(200, { ...protection, 'Content-Type': types[extname(file)] ?? 'application/octet-stream', 'Cache-Control': lasting ? 'public, max-age=31536000, immutable' : 'no-cache' })
  if (request.method === 'HEAD') return response.end()
  createReadStream(file).on('error', () => response.destroy()).pipe(response)
}

const gateway = http.createServer(async (request, response) => {
  try {
    if (!request.url.startsWith('/api/')) return serveApp(request, response)
    const body = await readBody(request)
    if (body) forward(request, response, body)
    else refuse(response, 413, 'That’s too much to send at once.')
  } catch {
    response.destroy()
  }
})
gateway.headersTimeout = 10_000
gateway.requestTimeout = 30_000
gateway.maxConnections = 1000

servers.forEach((server) => { server.last = 0; check(server) })
setInterval(() => servers.forEach(check), CHECK_EVERY).unref()
gateway.listen(PORT, '127.0.0.1', () => console.log(`Employee HRM on http://127.0.0.1:${PORT}`))
for (const signal of ['SIGINT', 'SIGTERM']) process.on(signal, () => { gateway.close(() => process.exit()); gateway.closeIdleConnections() })
