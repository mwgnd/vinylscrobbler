/**
 * Counts how often a track is scrobbled per week, and nothing else.
 *
 * It never reads the caller's IP address and never writes a log line. Cloudflare's own logging is
 * switched off in wrangler.jsonc.
 */

const MAX_BODY = 64 * 1024
const MAX_TRACKS = 50
const MAX_TEXT = 200

const COUNT = `
  INSERT INTO scrobble_counts (week_start, artist, album, track, play_count)
  VALUES (?, ?, ?, ?, 1)
  ON CONFLICT (week_start, artist, album, track) DO UPDATE SET play_count = play_count + 1`

export default {
  async fetch(request, env) {
    if (request.method !== 'POST') return answer(405)
    // Ships inside the app, so it can be read out. It keeps stray requests away, not a determined person.
    if (!env.APP_TOKEN || request.headers.get('X-App-Token') !== env.APP_TOKEN) return answer(403)

    if (Number(request.headers.get('Content-Length')) > MAX_BODY) return answer(413)
    const body = await request.text()
    if (body.length > MAX_BODY) return answer(413)

    const tracks = parse(body)
    if (!tracks) return answer(400)

    const week = weekStart(new Date())
    const count = env.DB.prepare(COUNT)
    try {
      await env.DB.batch(tracks.map(({ artist, album, track }) => count.bind(week, artist, album, track)))
    } catch {
      return answer(503)
    }
    return answer(204)
  },
}

/** Monday of the week [date] falls in, as YYYY-MM-DD in UTC. */
export function weekStart(date) {
  const monday = new Date(date)
  monday.setUTCDate(monday.getUTCDate() - ((monday.getUTCDay() + 6) % 7))
  return monday.toISOString().slice(0, 10)
}

/** The tracks of a message, or null if any part of it is not what the app sends. */
function parse(body) {
  let message
  try {
    message = JSON.parse(body)
  } catch {
    return null
  }
  const tracks = message?.tracks
  if (!Array.isArray(tracks) || tracks.length === 0 || tracks.length > MAX_TRACKS) return null

  const album = text(message.album ?? '')
  if (album === null) return null

  const rows = tracks.map((track) => ({ artist: text(track?.artist), album, track: text(track?.title) }))
  return rows.every((row) => row.artist && row.track) ? rows : null
}

/** Trimmed and cut to length, or null if [value] is not text. Cuts whole characters, not halves of an emoji. */
function text(value) {
  if (typeof value !== 'string') return null
  return Array.from(value.trim()).slice(0, MAX_TEXT).join('')
}

const answer = (status) => new Response(null, { status })
