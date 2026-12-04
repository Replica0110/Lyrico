# Plugin Package Structure

How files are organized inside a plugin package, how `entry`, classic script assembly, and ESM loading work, and size limits.

## Standard Directory Layout

```text
<plugin-root>/
├── manifest.json       # [Required] Plugin manifest
├── source.js           # [Required] Entry script (configurable via manifest.entry)
├── lib/                # [Optional] Helpers (includeDirs for scripts, relative imports for ESM)
│   ├── 01_http.js
│   └── 02_parser.js
├── locales/            # [Optional] i18n resources (declared in manifest.i18n)
│   ├── en.json
│   └── zh-Hans.json
└── icon.png            # [Optional] Plugin icon (declared in manifest.icon)
```

## Entry Script (`entry`)

Specified via `entry` in `manifest.json` (defaults to `"source.js"`):

- Classic entries must end with `.js`; ESM entries accept `.js` / `.mjs`. Both must be safe relative paths inside the plugin root (no `..`, `\`, `\0`, or leading `/`).
- File size ≤ **1 MB**.
- `scriptType` defaults to `script`, with callbacks exposed as global functions:

```javascript
// source.js (classic script)
function searchSongs(request) {
  return [];
}
```

For ESM, declare `scriptType: "module"` and `minHostApiVersion: 5`, and expose named exports such as `export function searchSongs(request) { ... }`. Import helpers via relative paths inside the package instead of `includeDirs` or `include()`. See [ESM Module Entry](./manifest.md#esm-module-entry-host-api5) for examples and import restrictions.

## Helper Scripts (`includeDirs` & `include()`)

The following assembly mechanism applies only to classic scripts (`scriptType: "script"`). Split shared code into subdirectories such as `lib/` and declare them in `manifest.json`:

```json
{
  "includeDirs": ["lib"]
}
```

- Paths must be relative subdirectories inside the plugin root (not `"."`).
- **Assembly order**: All `.js` files inside `includeDirs` are sorted by relative path and prepended before the entry script, each tagged with `//# sourceURL=...` for debugging.
- Helper scripts may call `include("lib/01_http.js")` to assert dependencies. Because scripts are pre-concatenated at startup, `include()` validates that the path belongs to declared `includeDirs` and throws otherwise.

## Icon (`icon`)

Set `"icon": "icon.png"` to a relative path inside the plugin root (`png`, `jpg`, `jpeg`, or `webp`).

## Multi-Plugin ZIP Packages

A single ZIP archive can contain multiple plugin directories, each with its own `manifest.json`:

```text
plugins.zip
├── com.plugin1.source/
│   ├── manifest.json
│   └── source.js
└── com.plugin2.source/
    ├── manifest.json
    └── source.js
```

::: warning Note
- Top-level shared folders outside any plugin root (e.g. `shared/`) are ignored during installation.
- Nested plugins inside another plugin's directory are automatically excluded.
- Packages distributed via online subscriptions must contain **only one** plugin.
:::

## Limits Quick Reference

| Limit | Maximum |
| --- | --- |
| `manifest.json` size | 128 KB |
| Entry script size | 1 MB |
| Each ESM module | 1 MiB |
| Single plugin total size | 5 MB |
| Unzipped archive total size | 30 MB |
| Files / plugins / path depth per ZIP | 1000 / 20 / 16 |
