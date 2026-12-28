# Architecture & Lifecycle

For maintainers and plugin developers: how Lyrico validates, isolates, loads, and runs JavaScript plugins.

## Runtime Model

Lyrico plugins run inside an embedded **QuickJS** engine on Android, communicating with the Kotlin host over JNI:

- **Manifest stays static**: Declares only identity, version, entry point, capabilities, and `configFields`—never which fields it returns or how tags are written.
- **Data boundary**: Plugins only return standard `fields` and private `internal` context; they never read or write local audio files directly.
- **Per-plugin thread isolation**: Each plugin runs on its own single-thread executor (`QuickJS-<pluginId>`) with lazy initialization—the JS runtime only starts when a search/lyrics/cover call is actually made.

## Lifecycle

### 1. Import & Validation

Whether imported from a local ZIP or downloaded via subscription, packages are extracted to a staging directory and validated:

- **ID format**: Reverse-domain pattern `^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z][a-zA-Z0-9_]*)+$`.
- **Version bounds**: `apiVersion` in `1..5`; `minHostApiVersion` ≤ `5`.
- **Execution format**: When `scriptType` is `module`, the plugin must declare `minHostApiVersion >= 5` and `includeDirs` must be empty.
- **Path safety**: No empty names, `\0`, absolute paths, backslashes `\`, `..` traversal, or symlink escapes; `entry` must exist and be `.js` for `script`, `.js`/`.mjs` for `module`.
- **Size & count limits**:
  - Unzipped archive ≤ `30 MB`, max `100` plugins, `1000` files, path depth ≤ `16`
  - Single plugin ≤ `5 MB`, `manifest.json` ≤ `128 KB`, entry script and each module file ≤ `1 MB`
- **Version check**: Compares `versionCode` against any installed version (install, update, overwrite, or downgrade).

Valid plugins are atomically published to an isolated directory; stale directories from previous versions are cleaned up on the next app launch.

### 2. Script Assembly

When `scriptType` defaults to `script`, the host concatenates scripts in this order:

1. Host `Platform` APIs and `include()` bootstrap.
2. All `.js` files inside `includeDirs` (in declared directory order, sorted by relative path).
3. The `entry` script (e.g., `source.js`).

When `scriptType` is `module`, nothing is concatenated and `include()` is not injected: on first call the host loads the ESM entry and its relatively imported dependencies from the plugin install directory, and callbacks open only after module initialization completes. Format and limits are in [ESM Module Entry](./manifest.md#esm-module-entry-host-api5).

### 3. Routing & Invocation

- **Single-song Main Search / Batch Match Tags**: Queries enabled Metadata Sources via `searchSongs`. Lyrics tabs/actions appear in Main Search details only if the same plugin also declares `getLyrics`.
- **Standalone Lyrics Search / Batch Match Lyrics**: Queries enabled Lyrics Sources. If the plugin also declares `searchSongs`, users select a song from that plugin first before calling its `getLyrics`; otherwise (API 4+) `getLyrics` is called directly for candidates.
- **Standalone Cover Search / Batch Match Covers**: Queries enabled Cover Sources via `searchCovers`.

Song IDs and `internal` contexts are **never shared across plugins**—even in the "All" tab, each result is handled only by the plugin that produced it.

`ScriptSearchSource` serializes the request to JSON and calls the plugin global function (`script`) or the entry named export (`module`) over JNI. Plugins return a JavaScript value or a Promise; JNI drives QuickJS microtasks until it settles, then serializes once.

### 4. Runtime Limits & Cancellation

| Limit | Value |
| --- | --- |
| QuickJS heap memory | `64 MB` |
| QuickJS stack size | `2 MB` |
| Default execution timeout | `15 s` |
| UI-triggered operation timeout | `30 s` |
| HTTP response body limit | `8 MiB` |
| Microtask budget per initialization or call | `100,000` |

Cancellation from the UI or batch worker propagates to QuickJS interrupt checks and active HTTP requests.

Interruption, microtask budget exhaustion, or an unresolvable Promise discards the current runtime instance and the next call re-initializes; an ordinary settled Promise rejection does not reset module state.

### 5. Disabling & Uninstalling

- **Disable**: Updates the capability's enabled flag and releases cached runtime instances while keeping files and settings.
- **Uninstall**: Removes database records, shuts down the runtime, and deletes settings; files are cleaned up on the next app launch so in-flight calls can finish safely.

## Online Distribution

Online catalogs contain `schemaVersion` and a `plugins` array. Downloads enforce HTTP/HTTPS, byte size, and `SHA-256` verification, and online ZIPs must contain exactly one matching plugin (local multi-plugin ZIPs remain supported). Update checks merge enabled subscriptions with each installed plugin's `updateUrl` (requesting each unique URL once, up to 3 concurrent downloads).
