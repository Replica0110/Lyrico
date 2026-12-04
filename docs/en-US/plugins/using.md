# Using Plugins

Plugins provide online song, lyrics, and cover search for Lyrico. The current version supports plugin protocol API 1–5 and Host API 1–5; ESM plugins require Host API 5. If installation reports an unsupported protocol or host version, update Lyrico first.

## Importing Local ZIP Packages

Official plugins are available in [Lyrico-Plugins](https://github.com/Replica0110/Lyrico-Plugins). Plugins are distributed as `.zip` archives (a single ZIP can contain multiple plugins).

1. Go to **Settings → Online Search → Plugin Management**.
2. Tap the import button in the top-right corner and select the `.zip` file.
3. Check the detected plugins you want to install and tap **Install** (invalid plugins display their error reason).

## Online Subscriptions & Updates

You can also install and update plugins from online catalogs:

1. In **Plugin Management**, open **Online Subscriptions** from the top-right menu and add an HTTP/HTTPS catalog URL (name optional).
2. Open a subscription to view available plugins and versions, then tap **Install / Update / Downgrade** directly.
3. Tap **Refresh** in Plugin Management or Subscriptions to check for updates (including each installed plugin's own `updateUrl`).
4. If multiple sources offer the same version with different packages, you will be prompted to pick a source.

::: tip Note
Disabling or deleting a subscription never uninstalls plugins or clears their settings. Downloads and installs can be cancelled anytime without affecting existing installations.
:::

## Enabling & Reordering

Plugin Management has three independent tabs: **Metadata Sources**, **Lyrics Sources**, and **Cover Sources**.

- Newly installed plugins are **disabled by default**—enable the switch in each tab where you want the plugin active.
- **Metadata Sources** controls both single-song Main Search and batch Match Tags; **Lyrics Sources** and **Cover Sources** control their respective single and batch flows.
- Long-press and drag items to adjust priority; higher items are queried first.

## Configuring Plugins

Tap a plugin item to open its settings:

- Fill in parameters such as Token, API Key, region, or cover size, then tap **✓** to save (applies to the next search).
- If a plugin declares no config fields, the page shows only its installation source info.

::: warning Note
Password fields are masked in the UI but still passed to the plugin at runtime. Only enter sensitive credentials in plugins you trust.
:::

## Disabling, Updating & Uninstalling

- **Disable**: Turn off the switch in the corresponding tab; files and settings are preserved.
- **Update**: Update from Online Subscriptions or import a newer ZIP package.
- **Uninstall**: Permanently deletes plugin files and settings.

## Troubleshooting

- **No search results**: Verify the switch is enabled in the matching tab, check if the plugin supports that capability, ensure required tokens/keys are saved, check your network, or inspect **Settings → Troubleshooting → App Logs** filtered by **Plugin / Network**.
- **Import failed**: Usually caused by a missing/invalid `manifest.json`, invalid plugin ID, unsupported `apiVersion`, illegal entry script path, or exceeding size limits.
