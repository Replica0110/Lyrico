# API Versions & Migration

## Two Separate Version Fields

Do not confuse `apiVersion` and `minHostApiVersion` in `manifest.json`:

| Field | Current Max | Controls |
| --- | --- | --- |
| `apiVersion` | `5` | Request/response protocol for `searchSongs`, `getLyrics`, and `searchCovers` |
| `minHostApiVersion` | `4` | Available `Platform.*` host functions |

For example, a plugin using API 5 lyrics extensions with only `Platform.http` should declare `"apiVersion": 5, "minHostApiVersion": 1`. Plugins declaring higher versions than supported are rejected on install.

Check runtime capabilities in JS via `Platform.runtime.getInfo()`:

```javascript
const info = Platform.runtime.getInfo();
// info.pluginApiVersion, info.hostApiVersion, info.supportedHostApis
```

## Version History

| Version | Key Changes |
| --- | --- |
| **API 1** | Base callbacks: `searchSongs`, `getLyrics` (single result or `null`), `searchCovers`; base `Platform.*` APIs. |
| **API 2** | Callback protocol unchanged; **Host API 2** adds `Platform.base64.encodeUrlText` / `decodeUrlText` / `encodeUrlBytes` / `decodeUrlBytes` / `toUrl` / `fromUrl`. |
| **API 3** | Callback protocol unchanged; **Host API 3** adds plugin-isolated string cache `Platform.cache` (`get` / `set` / `remove` / `clear`). |
| **API 4** | `getLyrics` returns a candidate array `LyricsResult[]` (with `tags.ti/ar/al/date`) and supports pagination; `searchCovers` requires `title/artist/album/date` and cover URL (`id` optional). **Host API 4** adds `Platform.i18n`. |
| **API 5** | Extends `structured` lyrics with word-level `romanization`, line extensions, `agents`, `metadata`, `timing`, `language`, `bodyDur`, and multi-syllable Ruby annotations (see [Plugin Functions](./plugin-functions.md)). |

## Migration Guides

### API 3 → API 4

1. Set `apiVersion` to `4` and list implemented `capabilities`.
2. Return an array from `getLyrics` (`[]` when empty), including `tags.ti`, `tags.ar`, `tags.al`, and `tags.date`.
3. Ensure `searchCovers` items include `title`, `artist`, `album`, `date`, and cover URL.
4. **Return JS objects/arrays directly—never call `JSON.stringify` on the return value**.

### API 4 → API 5

1. Set `apiVersion` to `5` while keeping API 4 candidate arrays and `tags`.
2. Optionally add `agents`, `metadata`, `timing`, `language`, `bodyDur`, word-level romanization, or Ruby annotations to `structured` lyrics.
3. Keep `minHostApiVersion` at `1`–`4` based on `Platform.*` usage (**do not set it to 5**).

## Common Errors

Run `validate` and `test --json` in [plugin-devkit](./debugging.md) first to inspect `raw` and `errors`:

| Error / Symptom | Cause & Fix |
| --- | --- |
| Unsupported protocol / host API on install | Check `apiVersion` (≤ 5) and `minHostApiVersion` (≤ 4) |
| `returned JSON.stringify(...) instead of a JavaScript value` | Remove `JSON.stringify()` from your callback's `return` |
| `lyrics candidate[n] is missing ...` | API 4+ lyrics candidate lacks `tags.ti/ar/al/date` |
| `cover result[n] is missing ...` | API 4+ cover result lacks `title/artist/album/date` or cover URL |
| `InternalError: interrupted` | Exceeded QuickJS timeout (15 s); avoid serial batch requests in a single callback |
| `Platform.xxx is not a function` | Host/Devkit too old, or `minHostApiVersion` set too low |
