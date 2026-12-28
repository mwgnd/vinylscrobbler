# Scrobble counter

A Cloudflare Worker with a D1 database. The app sends it artist, album and tracks after a successful
scrobble, and it adds them up per week. That table is all there is:

| week_start | artist | album | track | play_count |
|---|---|---|---|---|
| 2026-12-28 | Miles Davis | Kind of Blue | So What | 3 |

No user, no device, no time of day, no IP address. The counter does not read the IP address, and
Cloudflare's logging is switched off in `wrangler.jsonc`.

## Test

```bash
npm test
```

Needs Node 24 or newer and no packages.

## Set up

Once for the real counter (`--env=""`), once more for debug builds (`--env test`). Sign in first, with
no more rights than the counter needs:

```bash
npx wrangler login --scopes account:read user:read workers:write workers_scripts:write d1:write
```

1. Create the databases. The location cannot be changed later, so do not leave out the last part:

   ```bash
   npx wrangler d1 create vinylscrobbler-stats --jurisdiction=eu
   npx wrangler d1 create vinylscrobbler-stats-test --jurisdiction=eu
   ```

2. Put the two ids into `wrangler.jsonc`.

3. Create the tables:

   ```bash
   npx wrangler d1 execute vinylscrobbler-stats --env="" --remote --file=schema.sql
   npx wrangler d1 execute vinylscrobbler-stats-test --env test --remote --file=schema.sql
   ```

4. Deploy, then set the token the app has to send. Until it is set, the counter refuses everything:

   ```bash
   npx wrangler deploy --env=""
   npx wrangler secret put APP_TOKEN --env=""
   npx wrangler deploy --env test
   npx wrangler secret put APP_TOKEN --env test
   ```

5. Add the addresses and tokens to `local.properties` in the root of the repository. Without them the
   app neither counts nor shows the switch.

   ```properties
   stats.url=
   stats.token=
   stats.testUrl=
   stats.testToken=
   ```

## Read the counts

```bash
npx wrangler d1 execute vinylscrobbler-stats --env="" --remote --json --command "SELECT * FROM scrobble_counts" > counts.json
```

```sql
-- all scrobbles of an artist
SELECT SUM(play_count) FROM scrobble_counts WHERE artist = 'Miles Davis';

-- scrobbles per week
SELECT week_start, SUM(play_count) FROM scrobble_counts GROUP BY week_start ORDER BY week_start;
```
