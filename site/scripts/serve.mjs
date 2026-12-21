// Serves dist/ the way Cloudflare Pages does: a file, or folder/index.html, or 404.html with status 404.
// Usage: node scripts/serve.mjs [port] [host]
import { createServer } from 'node:http'
import { readFile, stat } from 'node:fs/promises'
import { extname, join, normalize } from 'node:path'

const DIST = new URL('../dist/', import.meta.url).pathname
const PORT = Number(process.argv[2] ?? 4317)
const HOST = process.argv[3] ?? '127.0.0.1'
const TYPES = {
  '.html': 'text/html; charset=utf-8', '.js': 'text/javascript', '.css': 'text/css', '.webp': 'image/webp',
  '.png': 'image/png', '.svg': 'image/svg+xml', '.ttf': 'font/ttf', '.json': 'application/json', '.ico': 'image/x-icon',
}

async function file(path) {
  try {
    return (await stat(path)).isFile() ? path : null
  } catch {
    return null
  }
}

createServer(async (req, res) => {
  const url = decodeURIComponent(new URL(req.url ?? '/', 'http://x').pathname)
  const safe = normalize(url).replace(/^(\.\.[/\\])+/, '')
  const base = join(DIST, safe)
  if (!base.startsWith(DIST.slice(0, -1))) return res.writeHead(400).end()
  const found = (await file(base)) ?? (await file(join(base, 'index.html'))) ?? (await file(`${base}.html`))
  const path = found ?? join(DIST, '404.html')
  const type = TYPES[extname(path)] ?? 'application/octet-stream'
  const cache = path.includes('/assets/') ? 'public, max-age=31536000, immutable' : 'no-cache'
  res.writeHead(found ? 200 : 404, { 'Content-Type': type, 'Cache-Control': cache })
  res.end(await readFile(path))
}).listen(PORT, HOST, () => console.log(`serving dist on http://${HOST}:${PORT}`))
