# Data management

Path: **Settings → Data management**

Local and WebDAV backups include the app language, appearance, network, library, lyrics, artist, editing and plugin settings. Plugin settings include subscriptions, compact mode, custom names, enabled sources and their order.

::: warning Note
Backups are unencrypted and may contain plugin tokens and private subscription URLs. Keep backup files private and use a trusted WebDAV folder.
:::

## Local backup

- **Export Settings** saves your current settings in a ZIP file.
- **Import Settings** accepts the ZIP file without extracting it, or a JSON backup from an earlier version. New requests use the restored [proxy and timeout settings](./network.md). Changes to artist splitting rules may require rebuilding the artist index.

## WebDAV backup

Open **WebDAV account** and enter the WebDAV HTTPS address in **Server URL**. The **Backup path** defaults to `Lyrico`. Leave it blank to use the folder at the server URL directly.

Enter your username and password. You can use **Test connection** before tapping **Connect** to save the account. Lyrico creates missing folders when you first back up.

- **Back up to cloud** saves this device’s settings as `Lyrico.zip`. If a backup already exists, confirm before replacing it.
- **Restore from cloud** downloads the backup and asks before replacing settings on this device. On a new device, connect to the same folder first.

For Nutstore, enter `https://dav.jianguoyun.com/dav/` as the server URL, keep `Lyrico` as the backup path, and connect with your Nutstore username and an [app password](https://help.jianguoyun.com/?p=2064).

## Restoring on a new device

- Backups exclude WebDAV credentials, the library database, audio, lyric files, artwork and plugin files.
- Install your plugins and media players before restoring. The subscription list in the backup replaces the local list. Custom names, enabled sources and their order apply only to installed plugins.
- Select the music folders to scan again. Lyrico restores the artist poster folder only if the device already has read and write access.

## Cache Management

Path: **Settings → Data management → Storage and cache**

- View total cache usage and category proportions, select the categories to remove, then tap **Clear selected**.
- Some images and online data need to reload after cleanup.
