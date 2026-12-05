# Network

Path: **Settings → Network**

## Connection

- **Proxy**: Choose System default, Direct connection, or Custom. Custom proxies support HTTP and SOCKS5. Enter the address as `host:port`, for example `127.0.0.1:7890`; use `[::1]:7890` for IPv6.
- **Connection timeout**: Defaults to 10 seconds.
- **Read timeout**: Defaults to 30 seconds.

Both timeouts offer presets and a custom value from 1 to 120 seconds. Proxy and timeout changes take effect after restarting the app, including network settings restored from a settings backup.

Search plugins, image loading and exports, plugin subscriptions and downloads, and app update checks share these network settings. A plugin can explicitly override the timeouts for its requests; each plugin invocation remains subject to the [runtime limits](../../plugins/overview.md#_4-runtime-limits-cancellation).

## App Updates

- **Auto-check for updates**: Controls automatic app update checks.
- **Check for updates**: Checks for a new app version immediately. A new version opens the update dialog; otherwise, the result or error is shown. Repeated checks are disabled while a check is running.

Both automatic and manual app update checks are available here. Plugin updates remain in [Plugin Management or Online Subscriptions](../plugins.md).
