# Lyrico Plugins

Online search in Lyrico is powered by JavaScript plugins running inside an embedded QuickJS engine on Android.

## For Users

- [Using Plugins](./using.md) — Import local ZIPs, add online subscriptions, enable/reorder sources, configure settings, and troubleshoot.

## For Developers

Recommended reading order:

1. [Writing a Plugin from Scratch](./examples.md) — Complete working example and packaging walkthrough
2. [Plugin Package Structure](./composition.md) — Directory layout, entry script, `includeDirs`, and size limits
3. [Plugin Functions](./plugin-functions.md) — `searchSongs`, `getLyrics`, and `searchCovers` contracts
4. [Configuration & Runtime Fields](./config-metadata.md) — `request.config`, standard `fields`, and `internal` context
5. [Manifest Reference](./manifest.md) — All `manifest.json` fields, config UI controls, `dependency`, and update catalogs
6. [Host API Reference](./host-api.md) — `Platform.*` native APIs (HTTP, crypto, encoding, cache, XML, logging)

Additional references:

- [API Versions & Migration](./api-versions.md) — `apiVersion` (1–5) vs `minHostApiVersion` (1–4), migration guides, and troubleshooting
- [Plugin Internationalization](./i18n.md) — `@` key references, `locales/*.json`, and `Platform.i18n`
- [Local Debugging](./debugging.md) — Validate, test, and pack plugins on desktop with `plugin-devkit`
- [Architecture & Lifecycle](./overview.md) — How Lyrico validates, isolates, loads, and runs plugins

## Minimal Plugin Example

```text
com.example.source/
├── manifest.json
└── source.js
```

```json
// manifest.json
{
  "id": "com.example.source",
  "name": "Example Plugin",
  "versionCode": 1,
  "versionName": "1.0.0",
  "apiVersion": 5
}
```

```javascript
// source.js (must define global functions; ES Module import/export is not supported)
function searchSongs(request) {
  return [{ id: "12345", title: "Example Song", artist: "Example Artist" }];
}
```
