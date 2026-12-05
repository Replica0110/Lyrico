# Using Plugins

Lyrico has no built-in online music database. Searching for metadata, lyrics, and covers is powered by JavaScript plugins.

## Getting Plugins

Official plugins are available in [Lyrico-Plugins](https://github.com/Replica0110/Lyrico-Plugins) as `.zip` packages or online subscription URLs.

## Importing & Subscribing

Go to **Settings → Online Search → Plugin Management** and tap the import button in the top-right corner:

- **Import Local ZIP**: Pick a `.zip` file, check the plugins you want in the dialog, and tap **Install** (one ZIP may contain multiple plugins).
- **Online Subscriptions**: Open **Online Subscriptions** to add an HTTP/HTTPS catalog URL. Inside a subscription, you can install, update, or downgrade plugins directly and refresh to check for updates.

## Enabling & Ordering

Plugin Management has three independent tabs: **Metadata Sources**, **Lyrics Sources**, and **Cover Sources**.

- Newly installed plugins are **disabled by default**—turn on the switch in each tab where you want the plugin active.
- **Metadata Sources** controls both single-song Main Search and batch Match Tags; **Lyrics Sources** and **Cover Sources** control their respective single and batch flows.
- Long-press and drag entries to reorder priority; plugins higher in the list are queried first.

## Configuring Plugins

Tap a plugin row to open its settings:

- Enter parameters such as Token, API Key, region, or cover size, then tap **✓** to save (takes effect on the next search).
- You can also inspect the plugin's installation source at the bottom of the page.

::: tip Note
Which fields are written during batch matching—and whether to fill missing values or overwrite existing tags—is configured in the [Batch Matching](./batch.md#batch-matching-metadata-lyrics-covers) sheet.
:::

## Updating, Disabling & Uninstalling

- **Disable**: Turn off the switch in the corresponding tab; files and settings are kept.
- **Update**: Update via Online Subscriptions or import a newer ZIP package.
- **Uninstall**: Permanently deletes the plugin files and its settings.

## Troubleshooting

If searches return nothing or fail:

1. Verify the plugin switch is enabled in the right tab (**Metadata / Lyrics / Cover Sources**).
2. Check that required settings (such as API keys or tokens) are saved.
3. Check network connectivity, adjust the proxy or timeouts in [Network settings](./settings/network.md) if needed, or lower batch concurrency.
4. Inspect **Settings → Troubleshooting → App Logs** filtered by **Plugin** or **Network**.

Want to build your own plugin? See the [Plugin Documentation](../plugins/).
