import { serve } from '@hono/node-server'
import { randomBytes } from 'node:crypto'
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import { createApplication } from '../../upstream/320kbps-extension/src/application.ts'
import { createApp } from '../../upstream/lossless-extension/src/app.ts'

const host = process.env.AMBIENT_SERVER_HOST || '127.0.0.1'
const saavnPort = Number(process.env.AMBIENT_SAAVN_PORT || 8787)
const losslessPort = Number(process.env.AMBIENT_LOSSLESS_PORT || 8788)
const localDir = join(process.cwd(), '.ambient-local')
mkdirSync(localDir, { recursive: true })
const secretFile = join(localDir, 'lossless-id-secret')
let secret = process.env.QOBUZ_ID_SECRET
if (!secret) {
  try {
    secret = readFileSync(secretFile, 'utf8').trim()
  } catch (error) {
    if ((error as NodeJS.ErrnoException).code !== 'ENOENT') throw error
    secret = randomBytes(32).toString('hex')
    writeFileSync(secretFile, secret, { mode: 0o600, flag: 'wx' })
  }
}

const saavn = createApplication()
saavn.get('/manifest.json', context => context.json({
  id: 'com.aslns.ambientnoise.saavn', name: 'JioSaavn 320 kbps',
  version: '1.0.0', resources: ['search', 'stream']
}))
const lossless = createApp({ ...process.env, QOBUZ_ID_SECRET: secret })
const servers = [
  serve({ fetch: saavn.fetch, port: saavnPort, hostname: host }),
  serve({ fetch: request => lossless.fetch(request), port: losslessPort, hostname: host })
]
console.log(`Ambient Noise sources: 320 kbps http://${host}:${saavnPort} ; lossless http://${host}:${losslessPort}`)
console.log('Add these URLs in Sources. For a phone or TV, set AMBIENT_SERVER_HOST and use the computer LAN address.')
const close = () => { for (const server of servers) server.close() }
process.on('SIGINT', close)
process.on('SIGTERM', close)
