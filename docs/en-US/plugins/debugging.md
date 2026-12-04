# Local Debugging

Use `plugin-devkit` in [Lyrico-Plugins](https://github.com/Replica0110/Lyrico-Plugins) (`tools/plugin-devkit/`) to validate, test, and pack plugins on your computer before sideloading onto Android.

Requirements: **Node.js 20+** and **`curl`**.

## Running Devkit

From the `Lyrico-Plugins` repository root:

```bash
node tools/plugin-devkit/src/cli.js validate ./my-plugin
node tools/plugin-devkit/src/cli.js inspect ./my-plugin
node tools/plugin-devkit/src/cli.js test ./my-plugin searchSongs --keyword "晴天"
node tools/plugin-devkit/src/cli.js pack ./my-plugin
```

Or run `npm link` inside `tools/plugin-devkit` to use `lyrico-plugin` globally.

ESM plugins require a Devkit with Host API 5 support. Enable Node VM modules when running `test`:

```bash
node --experimental-vm-modules tools/plugin-devkit/src/cli.js test ./my-plugin searchSongs --keyword "晴天"
```

## Common Commands

### 1. Validate (`validate`)

```bash
lyrico-plugin validate ./my-plugin
```

Checks `manifest.json` schema, ID/version bounds, path safety, `capabilities`, `configFields`, `i18n` completeness, and size limits.

### 2. Inspect (`inspect`)

```bash
lyrico-plugin inspect ./my-plugin
# Check localized output for specific locales
lyrico-plugin inspect ./my-plugin --locales zh-CN,en --json
```

Prints plugin metadata, capabilities, config fields, and either classic script assembly order or the ESM entry file. ESM dependencies are loaded through imports during execution.

### 3. Test Functions (`test`)

```bash
# Search songs
lyrico-plugin test ./my-plugin searchSongs --keyword "晴天" --page-size 5

# Search covers
lyrico-plugin test ./my-plugin searchCovers --keyword "晴天"

# Fetch lyrics (pass a song JSON file)
lyrico-plugin test ./my-plugin getLyrics --song ./song.json --logs
```

Add `--json` to print the full `request`, raw return value (`raw`), host-parsed result (`parsed`), `warnings`, and `errors`.

**Simulating user config**: Pass `--config ./config.json`:

```json
{
  "api_key": "xxx",
  "region": "cn"
}
```

### 4. Pack (`pack`)

```bash
lyrico-plugin pack ./my-plugin
# Outputs dist/<plugin-id>-<versionName>.zip by default (override with --out)
```

## Caveats

`plugin-devkit` emulates the host in Node.js—networking, TLS fingerprints, system User-Agent, and minor JS engine details still differ from Android QuickJS. Always verify on a real device in Lyrico before releasing.
