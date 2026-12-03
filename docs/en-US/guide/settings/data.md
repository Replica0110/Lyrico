# Data Management

Path: **Settings → Data Management**

## Settings Backup

- **Export Settings**: Saves app preferences (UI style and theme, plugin enabled state/order/config, lyrics and ReplayGain settings, artist splitting rules, edit fields, batch matching settings) to a JSON file.
- **Import Settings**: Restores preferences from an exported JSON file. Appearance changes take effect immediately; index-related rules (such as artist splitting) may require refreshing folders or rebuilding the artist index.

::: warning Note
Settings backup does **not** include audio files, lyrics/cover data, the library database, or installed plugin files.
:::

## Cache Management

- **Clear Cache**: Inspect image, network, external, and temporary cache sizes and clear them. Never deletes audio files or saved tags.
