# Data Management

Path: **Settings → Data Management**

## Settings Backup

- **Export Settings**: Saves app preferences (UI style and theme, plugin enabled state/order/config, network and automatic update check settings, lyrics and ReplayGain settings, artist splitting rules, edit fields, batch matching settings) to a JSON file.
- **Import Settings**: Restores preferences from an exported JSON file. Appearance changes take effect immediately. New requests use the restored [proxy and timeout settings](./network.md) right away. Index-related rules (such as artist splitting) may require refreshing folders or rebuilding the artist index.

::: warning Note
Settings backup does **not** include audio files, lyrics/cover data, the library database, or installed plugin files.
:::

## Cache Management

Path: **Settings → Data Management → Storage and cache**

- View total cache usage and category proportions, select the categories to remove, then tap **Clear selected**.
- Some images and online data need to reload after cleanup.
