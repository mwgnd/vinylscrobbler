-- One row per track and week. Nothing here says who scrobbled, when exactly, or from where.
--
-- WITHOUT ROWID is on purpose: SQLite would otherwise number the rows in the order they arrive,
-- which tells what was played one after the other.
CREATE TABLE IF NOT EXISTS scrobble_counts (
  week_start TEXT NOT NULL,             -- Monday of the week in UTC, e.g. 2026-12-28
  artist     TEXT NOT NULL,
  album      TEXT NOT NULL,             -- empty when unknown, never NULL: NULLs would not add up
  track      TEXT NOT NULL,
  play_count INTEGER NOT NULL,
  PRIMARY KEY (week_start, artist, album, track)
) WITHOUT ROWID;
