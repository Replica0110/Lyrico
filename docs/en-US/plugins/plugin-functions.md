# Plugin Functions

Classic scripts (`scriptType: "script"`, the default) expose global functions. ESM entries (`scriptType: "module"`, requiring Host API5) expose named exports such as `export function searchSongs(request) { ... }`; default exports and global functions are not used as ESM callbacks. See [ESM module entries](./manifest.md#esm-module-entry-host-api5). The host passes a JS object and expects a JS object, array, string, or `null`, or a Promise resolving to one of these values—**never call `JSON.stringify()` on the return value**.

| Function | Capability | Return Value |
| --- | --- | --- |
| `searchSongs(request)` | `searchSongs` | Array of song objects (or `{ items / results / songs / data }`) |
| `getLyrics(request)` | `getLyrics` | API 4–5: array of lyrics objects; API 1–3: single lyrics object, string, or `null` |
| `searchCovers(request)` | `searchCovers` | Array of cover objects |

## `searchSongs(request)`

### Request

```json
{
  "keyword": "Example Song",
  "page": 1,
  "pageSize": 20,
  "separator": "/",
  "config": { "cover_size": "1200" }
}
```

### Return Format

Common key aliases are accepted (`id`/`songId`/`trackId`, `title`/`name`/`songName`, `artist`/`artists`/`singer`, `album`/`albumName`, `duration`/`durationMs`/`duration_ms`, `date`/`releaseDate`/`release_date`, `trackNumber`/`track_number`, `picUrl`/`coverUrl`/`cover_url`/`artworkUrl`). `artist` also accepts a string array.

Include `fields` (standard metadata) and `internal` (private context) in each item:

```javascript
function searchSongs(request) {
  return [{
    id: "12345",
    title: "Example Song",
    artist: "Example Artist",
    album: "Example Album",
    duration: 240000,
    date: "2024-01-01",
    picUrl: "https://cdn.example.com/cover.jpg",
    fields: {
      title: "Example Song",
      artist: "Example Artist",
      album: "Example Album",
      date: "2024-01-01",
      cover_url: "https://cdn.example.com/cover.jpg"
    },
    internal: {
      song_id: "12345",
      lyrics_id: "abc"
    }
  }];
}
```

See [Configuration & Runtime Fields](./config-metadata.md) for the allowed keys in `fields` and limits on `internal`.

## `getLyrics(request)`

### Request

```json
{
  "song": {
    "id": "12345",
    "title": "Example Song",
    "artist": "Example Artist",
    "album": "Example Album",
    "duration": 240000,
    "fields": { "title": "Example Song" },
    "internal": { "lyrics_id": "abc" }
  },
  "page": 1,
  "pageSize": 20,
  "config": {}
}
```

- If the plugin also declares `searchSongs`, users select a song from `searchSongs` first and the chosen `song` (including `internal`) is passed to `getLyrics`.
- If the plugin only declares `getLyrics` (API 4+), `getLyrics` is called directly with local track metadata.

### Return Format (Array in API 4–5; `[]` when empty)

Each candidate must include `type` and `tags` (`ti` title, `ar` artist, `al` album, `date` year):

#### 1. Raw Text (`raw*` types)

```javascript
function getLyrics(request) {
  return [{
    type: "rawPlainLrc",
    tags: { ti: "Example Song", ar: "Example Artist", al: "Example Album", date: "2024" },
    rawPlainLrc: "[00:00.00]First line\n[00:05.00]Second line"
  }];
}
```

Supported raw `type` values (matching the content property name): `rawPlainLrc`, `rawVerbatimLrc`, `rawEnhancedLrc`, `rawMultiPersonEnhancedLrc`, and `rawTtml`.

#### 2. Structured Lyrics (`type: "structured"`)

```javascript
function getLyrics(request) {
  return [{
    type: "structured",
    tags: { ti: "Title", ar: "Artist", al: "Album", date: "2024" },
    original: [
      [0, 2000, [[0, 500, "First "], [500, 2000, "line"]]],
      [2000, 4000, [[2000, 3000, "Second "], [3000, 4000, "line"]]]
    ],
    translated: [
      [0, 2000, "第一行"],
      [2000, 4000, "第二行"]
    ],
    romanization: null
  }];
}
```

- **Line format**: `[lineStartMs, lineEndMs, textOrWords, extensions?]`. `original`, `translated`, and `romanization` each accept either a plain string or a word array `[[wordStartMs, wordEndMs, "text"], ...]`.
- **Ruby annotations (API 5)**: Words in `original` accept a 4th element `[[syllableStartMs, syllableEndMs, "ruby"], ...]` (pass `null` for missing boundaries).
- **TTML extensions (API 5)**:
  - `original` lines accept a 4th element `{ "ttm:agent": "v1", "itunes:song-part": "Verse", "divBegin": "0", "divEnd": "6000" }` (`divBegin`/`divEnd` only need to be on the first line of a section; `itunes:key` is auto-generated).
  - Optional top-level fields: `agents` (`[{ id, type?, name? }]`), `metadata` (`[{ name, namespace?, attributes?, text?, children? }]`), `timing` (`"Word"` / `"Line"`), `language`, `bodyDur`, `translatedLang`, `romanizationLang` (BCP 47 codes).
  - To preserve arbitrary unmodeled XML nodes intact, return `type: "rawTtml"`.

## `searchCovers(request)`

Called directly with `keyword`, `page`, `pageSize`, and `config` (no `searchSongs` required). In API 4–5, each item must include `title`, `artist`, `album`, `date` (or `year`), and a cover URL (`picUrl`/`coverUrl`, etc.); `id` is optional:

```javascript
function searchCovers(request) {
  return [{
    title: "Example Song",
    artist: "Example Artist",
    album: "Example Album",
    year: "2024",
    picUrl: "https://cdn.example.com/cover.jpg"
  }];
}
```

## Error Handling

Wrap network calls and parsing in `try...catch` and log failures via `Platform.log.warn` or `Platform.log.error`. Uncaught exceptions are logged by the host and the call is ignored.
