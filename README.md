# Spotify → YouTube Music Sync

A Spring Boot application that copies **all of your Spotify Liked Songs into a new YouTube Music playlist**.

You connect both accounts once via OAuth, hit one endpoint, and the app fetches every liked song from Spotify, finds the matching track on YouTube, creates a private playlist on your YouTube account, and fills it. It reports back exactly what matched and what didn't.

---

## What it does

1. **Fetches** every saved track from Spotify (`/me/tracks`), paginating 50 at a time — no cap on library size.
2. **Matches** each track on YouTube using a three-tier strategy chain (below), stopping at the first hit.
3. **Creates** a new **private** YouTube playlist (default name: `Spotify Liked Songs`).
4. **Adds** every matched video to that playlist, one at a time; a single failed insert doesn't abort the run.
5. **Returns** a JSON summary: matched tracks, unmatched tracks, per-track errors, total processed, and the new playlist ID.

Your Spotify library is never modified — this is a one-way copy.

---

## Matching strategy

Tracks are matched by a chain of strategies run in priority order (`TrackMatchingService`). The first one that returns a video ID wins.

| Tier | Strategy | How it works | Threshold |
|------|----------|--------------|-----------|
| 1 | `IsrcMatchStrategy` | Searches YouTube by the recording's ISRC code — a globally unique identifier, so the highest-confidence match. Skipped if Spotify gave no ISRC. | exact |
| 2 | `MetadataMatchStrategy` | Searches `"artist title"`, then compares the normalized `channel + video title` against the normalized `artist + track title` with Jaro-Winkler. Checks the top 5 results. | ≥ 0.85 |
| 3 | `FuzzySearchMatchStrategy` | Last resort. Searches title-only, then `title + album`, and keeps the best-scoring of the top 5 results. | ≥ 0.70 |

All searches are constrained to `videoCategoryId=10` (Music) so you get songs rather than interviews or reaction videos.

Before comparison, `TextNormalizer` lowercases text, strips accents (`café` → `cafe`), removes parenthetical noise like `(feat. X)` / `[Remix]` / `(Deluxe Edition)`, drops special characters, and collapses whitespace. Jaro-Winkler is implemented in-house — no external similarity library.

If all three tiers miss, the track lands in `unmatchedTracks` and the sync continues.

---

## Architecture

```
SyncController ─┐
                ├─> SyncOrchestrator ─┬─> SpotifyService  (source)  ─> SpotifyTrackMapper ─> Track
AuthController ─┘                     │
                                      ├─> TrackMatchingService ─> [ISRC → Metadata → Fuzzy]
                                      │
                                      └─> YouTubeService  (target)
```

- **`MusicProvider`** — the provider interface (`getLikedSongs`, `createPlaylist`, `addTracksToPlaylist`, `searchTrack`). `SpotifyService` implements the source half; `YouTubeService` the target half. Methods irrelevant to a provider's role throw `UnsupportedOperationException`.
- **`SyncOrchestrator`** — provider-agnostic pipeline driver. It only talks to the services and the matching chain, so swapping in Apple Music later means writing one new `MusicProvider`.
- **`MatchStrategy`** — the strategy interface; implementations are ordered with `@Order(1|2|3)` and injected as a `List` that Spring sorts for you.
- **`Track`** / **`SyncResult`** — immutable domain models with builders. `Track` requires a non-empty title and artist.
- **`DualProviderClientService`** — a custom `OAuth2AuthorizedClientService` that keys tokens by **registration ID only**, ignoring `principalName`. This is what makes the dual-login work (see the caveat below).
- **`RestClientConfig`** — two named `RestClient` beans: `spotifyRestClient` (`api.spotify.com/v1`) and `youtubeRestClient` (`googleapis.com/youtube/v3`).

### The dual-OAuth problem this solves

Logging into two OAuth providers in one Spring Security session is awkward: after you log in with Google (principal = your Google ID) and then Spotify (principal = your Spotify ID), the default `InMemoryOAuth2AuthorizedClientService` still has the Google token filed under the *Google* principal — and the app now looks it up under the *Spotify* principal, getting `null`.

`DualProviderClientService` stores tokens in a `ConcurrentHashMap` keyed by `spotify` / `google` alone, so both tokens stay reachable regardless of which provider you logged in with last. That's why the controllers pass a dummy `"_ignored_"` principal name.

**Consequence: this is single-user, local-use software.** The token map is global to the process and in-memory — everyone hitting the server shares the same two tokens, and a restart clears them. Do not deploy it as a multi-user service without swapping in a session- or database-backed store.

---

## Setup

### Prerequisites

- Java 17+
- Maven
- A Spotify Developer app
- A Google Cloud project with the YouTube Data API v3 enabled

### 1. Spotify credentials

At [developer.spotify.com/dashboard](https://developer.spotify.com/dashboard), create an app and add this redirect URI:

```
http://127.0.0.1:8080/login/oauth2/code/spotify
```

Required scope: `user-library-read`.

### 2. Google credentials

In the [Google Cloud Console](https://console.cloud.google.com/): enable **YouTube Data API v3**, then create an **OAuth 2.0 Client ID** of type *Web application* with redirect URI:

```
http://127.0.0.1:8080/login/oauth2/code/google
```

Required scope: `https://www.googleapis.com/auth/youtube`.

While your OAuth consent screen is in *Testing*, add your own Google account under **Test users** or the login will be rejected.

### 3. `application.yml`

Put this in `src/main/resources/` and fill in your four credentials (or, better, read them from environment variables as shown):

```yaml
spring:
  security:
    oauth2:
      client:
        registration:
          spotify:
            client-id: ${SPOTIFY_CLIENT_ID}
            client-secret: ${SPOTIFY_CLIENT_SECRET}
            authorization-grant-type: authorization_code
            redirect-uri: "{baseUrl}/login/oauth2/code/{registrationId}"
            scope:
              - user-library-read
            client-name: Spotify
          google:
            client-id: ${GOOGLE_CLIENT_ID}
            client-secret: ${GOOGLE_CLIENT_SECRET}
            scope:
              - https://www.googleapis.com/auth/youtube
              - openid
              - profile
        provider:
          spotify:
            authorization-uri: https://accounts.spotify.com/authorize
            token-uri: https://accounts.spotify.com/api/token
            user-info-uri: https://api.spotify.com/v1/me
            user-name-attribute: id

logging:
  level:
    com.example.Spotify_yt_sync: INFO
```

Never commit real credentials.

### 4. Run

```bash
export SPOTIFY_CLIENT_ID=...   SPOTIFY_CLIENT_SECRET=...
export GOOGLE_CLIENT_ID=...    GOOGLE_CLIENT_SECRET=...

./mvnw spring-boot:run
```

The app starts on `http://127.0.0.1:8080`.

---

## Using it

### Step 1 — Connect both accounts

Open **http://127.0.0.1:8080/** in a browser. You'll get two buttons. Click **both**, one after the other:

- **Login with Google (YouTube)** → `/oauth2/authorization/google`
- **Login with Spotify** → `/oauth2/authorization/spotify`

Order doesn't matter, but you must complete both — the sync endpoints need both tokens.

### Step 2 — Confirm you're ready

```
GET /auth/status
```

```json
{
  "authenticated": true,
  "currentProvider": "spotify",
  "spotify": { "connected": true, "action": "Ready" },
  "google":  { "connected": true, "action": "Ready" },
  "readyToSync": true
}
```

Wait for `"readyToSync": true` before going further.

### Step 3 — Preview (recommended)

A dry run: matches every liked song but creates nothing. Use it to see your hit rate before spending API quota on writes.

```
GET /api/sync/preview
```

### Step 4 — Sync

```
POST /api/sync
POST /api/sync?playlistName=My%20Spotify%20Likes
```

Do this from the browser you authenticated in (the session cookie is what identifies you), or with the cookie attached:

```bash
curl -X POST "http://127.0.0.1:8080/api/sync?playlistName=Spotify%20Likes" \
     -b cookies.txt
```

Response:

```json
{
  "matchedTracks":   [ { "title": "...", "artist": "...", "album": "...", "isrc": "..." } ],
  "unmatchedTracks": [ ... ],
  "errors":          [ "Error matching 'Song X': ..." ],
  "totalProcessed":  412,
  "playlistId":      "PLxxxxxxxxxxxxxxxxxx",
  "matchedCount":    397,
  "unmatchedCount":  15
}
```

Open the playlist at `https://music.youtube.com/playlist?list=<playlistId>`. It's created **private** — change the visibility in YouTube if you want to share it.

### Other endpoints

| Method | Path | Purpose |
|--------|------|---------|
| `GET` | `/` | Landing page with the two login buttons |
| `GET` | `/auth/status` | Which providers are connected; `readyToSync` flag |
| `GET` | `/api/liked-songs` | Your Spotify liked songs as JSON — no YouTube calls, useful for a quick sanity check |
| `GET` | `/api/sync/preview` | Dry-run match, creates nothing |
| `POST` | `/api/sync` | Full sync; optional `playlistName` param |

---

## Things to know before a big sync

**YouTube API quota is the real constraint.** The Data API gives you 10,000 quota units/day by default. A `search.list` call costs **100 units** and `playlistItems.insert` costs **50**. So one track costs 100–300 units to match (one call per tier attempted) plus 50 to insert.

That works out to roughly **30–60 tracks per day** on the default quota. A 400-song library will exhaust the quota and the remaining tracks will fail to match. Options: request a quota increase from Google, or sync in batches across several days (each run creates a *new* playlist, so you'll want to merge or adjust the playlist name per batch).

**Access tokens expire.** Spotify tokens last an hour. If a long sync outlives the token you'll get a `401` wrapped as `ProviderAuthException` — re-login at `/` and run again.

**Tokens are lost on restart.** They live in a `ConcurrentHashMap`, so restarting the app means logging in with both providers again.

**Reruns are not idempotent.** Every `POST /api/sync` creates a brand-new playlist. There is no duplicate detection against an existing one.

**Matching is not perfect.** Tier 3 at 0.70 similarity can pick a cover, a live version, or a lyric video. Check `unmatchedTracks` and skim the resulting playlist. Live/remix/instrumental variants are the usual offenders because normalization deliberately strips the parenthetical text that distinguishes them.

**CSRF is disabled** and the token store is process-global — fine for `localhost`, unsafe on a public host.

---

## Error responses

| Status | When | Body |
|--------|------|------|
| `401` | One or both providers not connected, or a token expired mid-run | `{"error": "Authentication required for spotify", "message": "..."}` |
| `500` | Pipeline failure (`SyncException`) | `{"error": "Sync failed", "message": "..."}` |

Per-track failures never reach these — they're collected in the `errors` array of the result, and the track is counted as unmatched.

OAuth login failures redirect to `/auth/error?message=...` with the real provider error rather than Spring's generic "Invalid credentials" page.

---

## Project layout

```
com.example.Spotify_yt_sync
├── SpotifyYtSyncApplication.java   entry point
├── AuthController.java             landing page + /auth/status
├── config/
│   ├── SecurityConfig.java         filter chain, OAuth login, failure handler
│   ├── DualProviderClientService.java  registrationId-keyed token store
│   └── RestClientConfig.java       spotifyRestClient / youtubeRestClient beans
├── controller/SyncController.java  /api/sync, /api/sync/preview, /api/liked-songs
├── service/
│   ├── MusicProvider.java          provider contract
│   ├── SpotifyService.java         source: paginated liked-songs fetch
│   ├── YouTubeService.java         target: search, create playlist, insert items
│   ├── TrackMatchingService.java   runs the strategy chain
│   └── SyncOrchestrator.java       the 5-step pipeline + preview
├── strategy/
│   ├── MatchStrategy.java
│   ├── IsrcMatchStrategy.java          @Order(1)
│   ├── MetadataMatchStrategy.java      @Order(2)
│   └── FuzzySearchMatchStrategy.java   @Order(3)
├── mapper/                         SpotifyTrackMapper, YtTrackMapper
├── dto/                            spotify/ and youtube/ API shapes
├── Model/                          Track, Playlist, SyncResult
├── exception/                      ProviderAuthException, SyncException, TrackNotFoundException
└── util/TextNormalizer.java        normalization + Jaro-Winkler
```

---

## Extending it

- **New source or target** (Apple Music, Deezer): implement `MusicProvider`, add a `RestClient` bean and a mapper. `SyncOrchestrator` talks only to the interface.
- **New matching tier**: implement `MatchStrategy`, annotate `@Component @Order(n)`. `TrackMatchingService` picks it up automatically — no wiring to change.
- **Fewer quota units**: batch `playlistItems.insert` calls, or cache ISRC → videoId results so reruns skip the search entirely.
- **Persistent tokens**: replace `DualProviderClientService` with a JDBC-backed `OAuth2AuthorizedClientService` and store refresh tokens so long syncs survive expiry.# Spotify-yt-sync
