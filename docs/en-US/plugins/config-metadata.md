# Configuration & Runtime Fields

How data flows between the plugin and Lyrico host: `request.config` (user settings), `fields` (standard metadata), and `internal` (private context).

## 1. User Configuration (`request.config`)

Values saved in the plugin settings UI are passed via `request.config` on every plugin call:

```json
{
  "keyword": "晴天 周杰伦",
  "page": 1,
  "pageSize": 20,
  "config": {
    "api_key": "abc123",
    "lyrics_source": "official"
  }
}
```

- Every value in `request.config` is a **`string`**, including `switch` (`"true"` / `"false"`) and `number` (`"15"`).
- `type: "markdown"` items are display-only and omitted from `config`.
- Fields hidden by `dependency` still retain their saved or default values in `config`.

## 2. Standard Metadata Fields (`fields`)

Return taggable metadata in `searchSongs` results under `fields`. Unknown keys are ignored with a warning in debug logs:

| key | Meaning | Example |
| --- | --- | --- |
| `title` | Track title | `"晴天"` |
| `artist` | Artist | `"周杰伦"` |
| `album` | Album name | `"叶惠美"` |
| `album_artist` | Album artist | `"周杰伦"` |
| `genre` | Genre | `"Pop"` |
| `date` | Release date | `"2003-07-31"` |
| `track_number` | Track number | `"3"` |
| `disc_number` | Disc number | `"1"` |
| `composer` | Composer | `"周杰伦"` |
| `lyricist` | Lyricist | `"方文山"` |
| `comment` | Comment | `"..."` |
| `lyrics` | Lyrics (LRC text) | `"[00:00.00]晴天\n..."` |
| `cover_url` | Cover image URL | `"https://..."` |
| `language` | Language | `"Chinese"` |
| `copyright` | Copyright | `"© 2003 JVR Music"` |
| `rating` | Rating (0–100) | `"85"` |
| `replaygain_track_gain` | Track gain (dB) | `"-8.50 dB"` |
| `replaygain_track_peak` | Track peak | `"0.98"` |
| `replaygain_album_gain` | Album gain (dB) | `"-7.20 dB"` |
| `replaygain_album_peak` | Album peak | `"0.95"` |
| `replaygain_reference_loudness` | Reference loudness (LUFS) | `"-14.00 LUFS"` |

::: tip
Put platform song IDs, hashes, cookies, or tokens in `internal`, not `fields`.
:::

## 3. Plugin Private Context (`internal`)

`internal` stores private data for **the same plugin** to use in follow-up calls (such as `getLyrics` after `searchSongs`). It is never shown to users, never written to audio tags, and never passed to other plugins:

```json
{
  "id": "12345",
  "title": "晴天",
  "fields": { "title": "晴天" },
  "internal": {
    "song_id": "12345",
    "lyrics_id": "abc"
  }
}
```

In `getLyrics(request)`, read it back from `request.song.internal.lyrics_id`.

**Limits**: key ≤ `64` chars, value ≤ `4096` chars, max `64` entries (excess entries are silently dropped).

## 4. Host Write Policy

Whether `fields` values are written to audio files—and whether they only fill missing tags or overwrite existing ones—is controlled by the user in single-song apply or batch matching settings.
