# Manifest Reference

`manifest.json` sits in the plugin root directory and declares identity, version, entry point, capabilities, config UI, and update URL.

## Fields Overview

| Field | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `id` | `string` | Yes | - | Unique reverse-domain identifier (e.g. `com.example.source`) |
| `name` | `string` | Yes | - | Display name |
| `versionCode` | `int` | Yes | - | Integer version code (≥ 1, used for upgrade comparison) |
| `versionName` | `string` | Yes | - | Human-readable version string |
| `apiVersion` | `int` | Yes | - | Plugin protocol version (`1`–`5`) |
| `minHostApiVersion` | `int` | No | `1` | Minimum required Host API version (currently up to `5`) |
| `author` | `string` | No | `""` | Author name |
| `description` | `string` | No | `""` | Plugin description |
| `entry` | `string` | No | `"source.js"` | Relative path to entry script; `.js` / `.mjs` when `scriptType` is `module` |
| `scriptType` | `"script" \| "module"` | No | `"script"` | Execution format; ESM requires Host API5, see [ESM Module Entry](#esm-module-entry-host-api5) |
| `includeDirs` | `string[]` | No | `[]` | Helper script directories to pre-assemble; `script` format only |
| `icon` | `string \| null` | No | `null` | Relative path to icon (`png`/`jpg`/`jpeg`/`webp`) |
| `capabilities` | `string[]` | No | `[]` | Supported callbacks: `searchSongs`, `getLyrics`, `searchCovers` |
| `configFields` | `ConfigField[]` | No | `[]` | User configuration fields |
| `i18n` | `object \| null` | No | `null` | Localization resources; see [Plugin Internationalization](./i18n.md) |
| `updateUrl` | `string \| null` | No | `null` | Absolute HTTP/HTTPS URL to update catalog JSON |

## Capabilities (`capabilities`)

Plugins can declare any combination of the three capabilities independently (omitted or empty defaults to `searchSongs` only):

- `searchSongs`: Metadata source (single-song Main Search & batch Match Tags)
- `getLyrics`: Lyrics source (standalone lyrics search & batch Match Lyrics)
- `searchCovers`: Cover source (standalone cover search & batch Match Covers)

## ESM Module Entry (Host API5)

For ESM, set `scriptType: "module"` and `minHostApiVersion: 5`, and remove `includeDirs`. Choose `apiVersion` independently according to the callback result protocol:

```json
{
  "id": "com.example.esm",
  "name": "ESM Example",
  "versionCode": 1,
  "versionName": "1.0.0",
  "apiVersion": 5,
  "minHostApiVersion": 5,
  "scriptType": "module",
  "entry": "source.mjs",
  "capabilities": ["searchSongs"]
}
```

```javascript
// lib/keyword.js
export const normalizeKeyword = value => value.trim();
```

```javascript
// source.mjs
import { normalizeKeyword } from "./lib/keyword.js";

export function searchSongs(request) {
  const keyword = normalizeKeyword(request.keyword);
  Platform.log.debug("ESM", keyword);
  return [];
}
```

- Entry callbacks must be named exports; default-export objects and same-named globals are not called. Global host APIs such as `Platform` remain available, while module-local variables do not become globals.
- Static imports and dynamic `import()` must start with `./` or `../` and include the `.js` / `.mjs` extension. Paths must stay inside the plugin root after resolving symlinks. Each module is limited to 1 MiB; existing package size limits still apply.
- Each canonical module initializes once per runtime, with circular imports and re-exports supported. `import.meta.url` is a `lyrico-plugin:/...` identifier with a URL-encoded path; `import.meta.main` is `true` for the entry and `false` for dependencies.
- Top-level await and Promise callback results are supported; initialization or results must settle before calls or serialization continue. Rejections propagate their reason and stack. Only QuickJS microtasks are driven; `Platform.http` stays synchronous, with no timers or native async I/O. A pending Promise with an empty job queue raises an error.
- Import attributes, JSON/C modules, network modules, bare package names, and Node.js `require` are unsupported. Convert third-party dependencies to local ESM before packaging.

Omitting `scriptType` preserves script concatenation, `include()`, and global callbacks. See [Runtime Limits & Cancellation](./overview.md#_4-runtime-limits-cancellation) for execution limits and runtime disposal.

## Config Fields (`configFields`)

Lyrico generates a settings screen from `configFields` and passes saved values via `request.config`:

| Field | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `key` | `string` | Yes | - | Key name read via `request.config[key]` |
| `title` | `string` | Yes | - | Display label |
| `summary` | `string` | No | `null` | Helper text below the control |
| `group` | `string` | No | `""` | Card group title; empty groups into "Basic" |
| `type` | `string` | Yes | - | `text`, `password`, `number`, `switch`, `dropdown`, `textarea`, or `markdown` |
| `required` | `boolean` | No | `false` | Require non-empty value on save |
| `defaultValue` | `string` | No | `""` | Default value (rendered as Markdown body for `markdown` type, omitted from `config`) |
| `options` | `Option[]` | No | `[]` | Required for `dropdown`; items have `value`, `label`, and optional `summary` |
| `dependency` | `Dependency` | No | `null` | Conditional visibility rule |

### Example Config Fields

```json
[
  {
    "key": "help",
    "title": "Instructions",
    "type": "markdown",
    "defaultValue": "Obtain your **API Key** from the developer console."
  },
  {
    "key": "api_key",
    "title": "API Key",
    "group": "Auth",
    "type": "password",
    "required": true
  },
  {
    "key": "use_proxy",
    "title": "Use Proxy",
    "group": "Network",
    "type": "switch",
    "defaultValue": "false"
  },
  {
    "key": "proxy_url",
    "title": "Proxy URL",
    "group": "Network",
    "type": "text",
    "dependency": { "match": { "key": "use_proxy", "value": "true" } }
  },
  {
    "key": "cover_size",
    "title": "Cover Size",
    "group": "Preferences",
    "type": "dropdown",
    "defaultValue": "800",
    "options": [
      { "value": "300", "label": "300 × 300", "summary": "Save bandwidth" },
      { "value": "800", "label": "800 × 800" }
    ]
  }
]
```

### Conditional Visibility (`dependency`)

Supports four rule types:

- `match`: `{ "match": { "key": "use_proxy", "value": "true" } }`
- `and`: `{ "and": { "conditions": [ ... ] } }`
- `or`: `{ "or": { "conditions": [ ... ] } }`
- `not`: `{ "not": { "condition": { ... } } }`

## Online Catalog & Update Format

Online subscriptions and `updateUrl` use the same JSON format (always using a `plugins` array):

```json
{
  "schemaVersion": 1,
  "plugins": [
    {
      "id": "com.example.music",
      "name": "Music",
      "versionCode": 2,
      "versionName": "1.1.0",
      "apiVersion": 5,
      "minHostApiVersion": 4,
      "downloadUrl": "./com.example.music-1.1.0.zip",
      "sha256": "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
      "size": 123456,
      "changelog": "## 1.1.0\n\n- Fixed missing search results"
    }
  ]
}
```

- `downloadUrl` may be relative to the catalog URL; online ZIPs must contain **only one** matching plugin.
- `changelog` (Markdown) and `minHostApiVersion` (defaults to `1`) are optional; all other fields are required and must match the downloaded `manifest.json`.
- `updateUrl` must be an absolute HTTP/HTTPS URL without embedded credentials or `#` fragments.
