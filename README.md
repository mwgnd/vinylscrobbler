<div align="center">

<img src="play/icon-512.png" width="120" alt="VinylScrobbler">

# VinylScrobbler

**Your Discogs shelf, scrobbled to Last.fm.**

</div>

## Why this exists

I listen to a fair amount of vinyl alongside the usual streaming services. I'm also a longtime
Last.fm user, which meant the scrobbles from my record listening were always missing. I wrote this
app for myself, because I couldn't find anything adequate. My record collection is already
catalogued on Discogs, so connecting the two was the obvious move. It's published because I figured
there might be other people out there with this niche use case.

For transparency: I had never written an Android app before. My work and academic background is in
data analysis and data science, with plenty of R and Python experience — but, as I said, never an
app. So **this app is vibe coded**: written with Claude (Anthropic's Claude Code) doing the bulk of
the typing, with me steering the design, reviewing the result and deciding what ships. I'm not
going to present it as hand-crafted artisanal Kotlin, because it isn't.

Take that as you like. It means the code was reviewed by a human who cares about it working, and
it also means you should read it yourself before trusting it with anything that matters to you.
The whole thing is here — that's rather the point of it being open source.

## What it does

- Loads your complete Discogs collection with covers and caches it offline
- Search across albums and artists
- Works without a Discogs account: look the record up and scrobble it. Last.fm is the only account
  you need
- Compilations go out under the artist of each track, not under "Various"
- Tracklist grouped by sides (A/B), select single tracks, a whole side, or the entire record
- Scrobbles the selection to Last.fm with a confirmation right after
- German and English, follows the system language by default
- Light and dark theme
- Demo mode: browse a sample collection without connecting anything

## What it doesn't do

- **No background sync.** The collection refreshes on first launch, on pull-to-refresh, and via the
  resync button in settings. Nothing runs while the app is closed.
- **No listening detection.** Nothing hears your turntable — you tell the app what you put on.
- **No account of its own.** The app talks to Discogs and Last.fm directly. The only thing I run
  myself is a small counter for the anonymous statistics, see Privacy.

## Screenshots

<div align="center">
<img src="play/screenshot-1-connect.png" width="30%" alt="Connect screen">
<img src="play/screenshot-2-collection.png" width="30%" alt="Collection">
<img src="play/screenshot-3-tracklist.png" width="30%" alt="Tracklist">
</div>

## Privacy

No ads, no tracking, no crash reporting. Your Discogs OAuth token and your Last.fm session key stay
on the device and are excluded from Android backup and device-to-device transfer. Last.fm sign-in is
token-based, so the app never sees your password. If you use the app without a Discogs account, what
you search for goes to Discogs, without any sign-in.

The app counts which tracks are scrobbled. After a successful scrobble it sends artist, album and
track to a counter on Cloudflare, which stores how often each track was scrobbled per week. No
username, no device details, no IP address. This is on by default, and you can turn off "Anonymous
statistics" in the settings. The code is in [`counter/`](counter/), so you can check what is stored.

Full text: [Privacy policy](https://mwgnd.github.io/vinylscrobbler/privacy.html)

## Build it yourself

Requires JDK 17 and your own API credentials — mine are not in the repo.

1. Register an app with [Discogs](https://www.discogs.com/settings/developers) and get a
   [Last.fm API account](https://www.last.fm/api/account/create). The Discogs callback URL must be
   `vinylscrobbler://oauth/discogs`.
2. Put the keys in `local.properties` (gitignored):

   ```properties
   discogs.consumerKey=…
   discogs.consumerSecret=…
   lastfm.apiKey=…
   lastfm.apiSecret=…
   ```

3. Build:

   ```bash
   export JAVA_HOME=/path/to/jdk-17
   ./gradlew :app:assembleDebug
   ./gradlew :app:testDebugUnitTest
   ```

Without keys the app still builds and runs — it falls back to the demo collection.
Builds from this source count nothing and don't show the switch, because the counter's address and
key are not in the repo.

## Tech

Kotlin, Jetpack Compose, Material 3. MVVM with repositories and manual DI (no Hilt). Room for the
collection cache, DataStore for settings, Retrofit + OkHttp for both APIs, Coil for covers.
Discogs uses hand-rolled OAuth 1.0a for the collection and the app key alone for searching; Last.fm
uses its token-based web auth. minSdk 26. The counter is a
Cloudflare Worker with a D1 database.

## Licence

[GPL-3.0](LICENSE). Fork it, change it, ship it — but keep it open.
