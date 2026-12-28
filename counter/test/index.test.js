import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { DatabaseSync } from 'node:sqlite'
import { beforeEach, test } from 'node:test'
import counter, { weekStart } from '../src/index.js'

const schema = readFileSync(new URL('../schema.sql', import.meta.url), 'utf8')

/** The part of D1 the counter uses, on a real SQLite database in memory. */
class TestD1 {
  constructor() {
    this.sqlite = new DatabaseSync(':memory:')
    this.sqlite.exec(schema)
  }

  prepare(sql) {
    return { bind: (...values) => ({ sql, values }) }
  }

  async batch(statements) {
    this.sqlite.exec('BEGIN')
    try {
      for (const { sql, values } of statements) this.sqlite.prepare(sql).run(...values)
      this.sqlite.exec('COMMIT')
    } catch (error) {
      this.sqlite.exec('ROLLBACK')
      throw error
    }
  }

  rows() {
    return this.sqlite.prepare('SELECT * FROM scrobble_counts').all().map((row) => ({ ...row }))
  }
}

let db
let env

beforeEach(() => {
  db = new TestD1()
  env = { DB: db, APP_TOKEN: 'token' }
})

function request(body, { method = 'POST', headers = {} } = {}) {
  return new Request('https://counter.example/', {
    method,
    headers: { 'X-App-Token': 'token', ...headers },
    body: method === 'POST' ? (typeof body === 'string' ? body : JSON.stringify(body)) : undefined,
  })
}

const send = async (body, options) => (await counter.fetch(request(body, options), env)).status

// The very message the app sends, see HttpScrobbleCounterTest.
const KIND_OF_BLUE =
  '{"album":"Kind of Blue","tracks":[{"artist":"Miles Davis","title":"So What"},{"artist":"Miles Davis","title":"Blue in Green"}]}'

test('a record becomes one row per track', async () => {
  assert.equal(await send(KIND_OF_BLUE), 204)

  const week_start = weekStart(new Date())
  const row = { week_start, artist: 'Miles Davis', album: 'Kind of Blue', play_count: 1 }
  assert.deepEqual(db.rows(), [
    { ...row, track: 'Blue in Green' },
    { ...row, track: 'So What' },
  ])
})

test('the same track in the same week counts up', async () => {
  await send(KIND_OF_BLUE)
  await send({ album: 'Kind of Blue', tracks: [{ artist: 'Miles Davis', title: 'So What' }] })

  assert.deepEqual(db.rows().map((r) => [r.track, r.play_count]), [['Blue in Green', 1], ['So What', 2]])
})

test('a title that is on the record twice counts twice', async () => {
  const intro = { artist: 'Someone', title: 'Interlude' }
  await send({ album: 'LP', tracks: [intro, intro] })

  assert.deepEqual(db.rows().map((r) => r.play_count), [2])
})

test('every track of a compilation keeps its own artist', async () => {
  await send({ album: 'Sampler', tracks: [{ artist: 'A', title: 'One' }, { artist: 'B', title: 'Two' }] })

  assert.deepEqual(db.rows().map((r) => [r.artist, r.track]), [['A', 'One'], ['B', 'Two']])
})

test('records without an album share one row', async () => {
  const tracks = [{ artist: 'A', title: 'One' }]
  await send({ tracks })
  await send({ album: null, tracks })
  await send({ album: '  ', tracks })

  assert.deepEqual(db.rows().map((r) => [r.album, r.play_count]), [['', 3]])
})

test('the week starts on monday, utc, also across new year', () => {
  const week = (iso) => weekStart(new Date(iso))
  assert.equal(week('2026-12-27T23:59:59Z'), '2026-12-21') // Sunday
  assert.equal(week('2026-12-28T00:00:00Z'), '2026-12-28') // Monday
  assert.equal(week('2027-01-01T12:00:00Z'), '2026-12-28') // Friday
  assert.equal(week('2027-01-03T23:59:59Z'), '2026-12-28') // Sunday
  assert.equal(week('2027-01-04T00:00:00Z'), '2027-01-04') // Monday
})

test('long classical titles are cut, not refused', async () => {
  const title = '🎻'.repeat(300)
  assert.equal(await send({ album: 'x'.repeat(300), tracks: [{ artist: 'A', title }] }), 204)

  const [row] = db.rows()
  assert.equal(row.track, '🎻'.repeat(200))
  assert.equal(row.album, 'x'.repeat(200))
})

test('fifty tracks fit into one message, more do not', async () => {
  const tracks = (n) => Array.from({ length: n }, (_, i) => ({ artist: 'A', title: `T${i}` }))
  assert.equal(await send({ album: 'Box', tracks: tracks(51) }), 400)
  assert.equal(db.rows().length, 0)
  assert.equal(await send({ album: 'Box', tracks: tracks(50) }), 204)
  assert.equal(db.rows().length, 50)
})

test('anything that is not a list of tracks is refused', async () => {
  const good = { artist: 'A', title: 'One' }
  const bad = [
    'no json', 'null', '[]', '{}',
    { album: 'LP', tracks: [] },
    { album: 'LP', tracks: 'One' },
    { album: 7, tracks: [good] },
    { album: 'LP', tracks: [good, null] },
    { album: 'LP', tracks: [good, { artist: 'A' }] },
    { album: 'LP', tracks: [good, { artist: ' ', title: 'One' }] },
    { album: 'LP', tracks: [good, { artist: 'A', title: 5 }] },
  ]
  for (const body of bad) assert.equal(await send(body), 400, JSON.stringify(body))
  assert.equal(db.rows().length, 0)
})

test('a message over 64 KB is refused', async () => {
  assert.equal(await send(JSON.stringify({ album: 'x'.repeat(70_000), tracks: [{ artist: 'A', title: 'T' }] })), 413)
})

test('only the app may count', async () => {
  assert.equal(await send(KIND_OF_BLUE, { headers: { 'X-App-Token': 'wrong' } }), 403)
  assert.equal(await send(undefined, { method: 'GET' }), 405)

  // A counter that was deployed without its token must not be open to everyone.
  delete env.APP_TOKEN
  assert.equal(await send(KIND_OF_BLUE), 403)
  assert.equal(await send(KIND_OF_BLUE, { headers: { 'X-App-Token': 'undefined' } }), 403)
  assert.equal(db.rows().length, 0)
})

test('a database that takes nothing more answers 503', async () => {
  env.DB = { prepare: () => ({ bind: () => ({}) }), batch: async () => { throw new Error('limit') } }
  assert.equal(await send(KIND_OF_BLUE), 503)
})

test('the counter never touches the ip address and writes no logs', async (t) => {
  const written = ['log', 'info', 'warn', 'error', 'debug'].map((name) => t.mock.method(console, name, () => {}))
  const read = []
  const original = request(KIND_OF_BLUE, { headers: { 'CF-Connecting-IP': '203.0.113.7' } })
  const headers = { get: (name) => { read.push(name.toLowerCase()); return original.headers.get(name) } }
  const spied = new Proxy(original, {
    get: (target, key) => {
      if (key === 'headers') return headers
      if (key === 'cf') assert.fail('request.cf holds the location')
      const value = target[key]
      return typeof value === 'function' ? value.bind(target) : value
    },
  })

  assert.equal((await counter.fetch(spied, env)).status, 204)
  assert.deepEqual(read.filter((name) => !['x-app-token', 'content-length'].includes(name)), [])
  assert.ok(!JSON.stringify(db.rows()).includes('203.0.113.7'))
  for (const method of written) assert.equal(method.mock.callCount(), 0)
})

test('the table has five columns and no memory of the order', () => {
  const columns = db.sqlite.prepare('SELECT name FROM pragma_table_info(?)').all('scrobble_counts').map((c) => c.name)
  assert.deepEqual(columns, ['week_start', 'artist', 'album', 'track', 'play_count'])
  // A rowid would tell which track arrived first, and so what was played one after the other.
  assert.throws(() => db.sqlite.prepare('SELECT rowid FROM scrobble_counts').all(), /no such column/)
})
