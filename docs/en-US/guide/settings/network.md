# Network

Path: **Settings → Network**

## Connection

- **System default** uses the default Android network and system proxy.
- **Direct connection** skips the system proxy and uses the same non-VPN network for DNS and connections. Lyrico prefers Wi-Fi or Ethernet with verified internet access, followed by an existing cellular connection. Mobile data charges may apply.
- **Custom** supports HTTP and SOCKS5 proxies. Enter the address as `host:port`, for example `127.0.0.1:7890`. For IPv6, use `[::1]:7890`.

If a VPN is active, it must allow apps to bypass it. When no non-VPN network is available, direct requests fail without falling back to the VPN.

## Timeouts

- **Connection timeout** defaults to 10 seconds.
- **Read timeout** defaults to 30 seconds.

Both timeouts offer presets and a custom value from 1 to 120 seconds.

## Scope

After you save or restore proxy and timeout settings, new requests use them immediately. Requests already in progress keep their original settings.

Search plugins, image loading and exports, plugin subscriptions and downloads, and app update checks share these network settings. A plugin can override the timeouts for its requests. Each plugin invocation remains subject to the [runtime limits](../../plugins/overview.md#_4-runtime-limits-cancellation).

## App Updates

- **Auto-check for updates** controls whether Lyrico checks for new versions automatically.
- **Check for updates** checks for a new app version immediately. A new version opens the update dialog. Otherwise, Lyrico shows the result or error. Repeated checks are disabled while a check is running.

Both automatic and manual app update checks are available here. Plugin updates remain in [Plugin Management or Online Subscriptions](../plugins.md).
