# API Versions & Migration

## Two Separate Version Fields

Do not confuse `apiVersion` and `minHostApiVersion` in `manifest.json`:

| Field | Current Max | Controls |
| --- | --- | --- |
| `apiVersion` | `5` | Request/response protocol for `searchSongs`, `getLyrics`, and `searchCovers` |
| `minHostApiVersion` | `5` | Available `Platform.*` host functions and the script execution format |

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
| **API 5** | Extends `structured` lyrics with word-level `romanization`, line extensions, `agents`, `metadata`, `timing`, `language`, `bodyDur`, and multi-syllable Ruby annotations (see [Plugin Functions](./plugin-functions.md)). **Host API 5** adds the native ESM execution format `scriptType: "module"` (see [Manifest ESM notes](./manifest.md#esm-module-entry-host-api5)). |

## Migration Guides

### API 3 → API 4

1. Set `apiVersion` to `4` and list implemented `capabilities`.
2. Return an array from `getLyrics` (`[]` when empty), including `tags.ti`, `tags.ar`, `tags.al`, and `tags.date`.
3. Ensure `searchCovers` items include `title`, `artist`, `album`, `date`, and cover URL.
4. **Return JS objects/arrays directly—never call `JSON.stringify` on the return value**.

### API 4 → API 5

1. Set `apiVersion` to `5` while keeping API 4 candidate arrays and `tags`.
2. Optionally add `agents`, `metadata`, `timing`, `language`, `bodyDur`, word-level romanization, or Ruby annotations to `structured` lyrics.
3. Set `minHostApiVersion` by actual host requirement (`1`–`5`); i18n needs Host API4, ESM needs Host API5. Using only the API5 lyrics protocol does not require Host API5.

## Common Errors

Run `validate` and `test --json` in [plugin-devkit](./debugging.md) first to inspect `raw` and `errors`:

| Error / Symptom | Cause & Fix |
| --- | --- |
| Unsupported protocol / host API on install | Check `apiVersion` (≤ 5) and `minHostApiVersion` (≤ 5) |
| `returned JSON.stringify(...) instead of a JavaScript value` | Remove `JSON.stringify()` from your callback's `return` |
| `lyrics candidate[n] is missing ...` | API 4+ lyrics candidate lacks `tags.ti/ar/al/date` |
| `cover result[n] is missing ...` | API 4+ cover result lacks `title/artist/album/date` or cover URL |
| `InternalError: interrupted` | Exceeded QuickJS timeout (15 s); avoid serial batch requests in a single callback |
| `Platform.xxx is not a function` | Host/Devkit too old, or `minHostApiVersion` set too low |
| `Only relative .js/.mjs module imports are supported` | Module imports must start with `./` or `../` and spell out the extension; bare package names, network modules, and `require` are not supported |
| `Promise is still pending but no runnable jobs remain` | The Promise is still pending after the microtask queue empties. The host provides no timers or native async I/O, so it must settle through runnable microtasks |
