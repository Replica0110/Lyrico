# FAQ

## General

### Why doesn't tapping a song play it?

Tapping a song opens the tag editor. To play, tap **⋮ → Play Music** on a song row or use the play button in the editor's floating menu.

### Why does Lyrico request both Audio and Notification permissions on first launch?

- **Music and audio** (Required): Needed to scan, read, and write local audio files.
- **Notifications** (Optional on Android 13+): Used to show background progress for batch tasks.

You can re-enable denied permissions in **Settings → Apps → Lyrico → Permissions**.

### Why didn't my edits take effect after saving?

1. Tap **✓** in the top-right corner of the [single-song editor](./single-song.md). The editor closes after a successful save. Choosing **Discard changes** when going back exits without saving.
2. Check write permissions (on Android 11+, grant **All files access** in **Settings → Library Management** if needed).
3. Some players cache their own database—refresh the library inside your player.

### Saving fails when opening/sharing a file from another app?

The external app may only grant temporary read access. Grant Lyrico the **Music and audio** permission in Android system settings so it can write directly.

### How do I hide songs from Lyrico without deleting the files?

Go to **Settings → Library Management → Audio Folders** and choose **Hide Folder**. To hide individual tracks, move them into a separate folder and hide it.

### Artist posters: embedded image vs. poster folder—which takes priority?

Evaluated per artist: **embedded posters take priority**. Lyrico only checks the Artist Poster Folder when an artist has no embedded poster.

### I added a poster folder, why are artist posters still missing?

1. Make sure image files are in the **top level** of the selected folder (subfolders are ignored).
2. Check that filenames match artist names (e.g., `Jay Chou.jpg`; replace `\ / : * ? " < > |` with `_`, like `AC_DC.jpg`).
3. Check whether the artist already has an embedded poster (which overrides the folder).
4. Open **⋮ → Folder Details** on the poster folder page and confirm "Matched library artists" is greater than 0.

### One artist got split into multiple entries?

The artist’s name may contain a separator you’ve selected. Go to **Settings → Library management → [Artist split rules](./settings/library.md#artist-management)**. Under **No-split artists**, find or add the full name, check it, then rebuild the artist index. File tags stay unchanged.

## Interface

### How do I change the app language?

Go to **Settings → Appearance → App Language**. Changes take effect immediately without restarting.

### How do I switch the bottom bar between normal and floating?

Go to **Settings → Appearance → Bottom Bar Style**. Miuix and SaltUI save their top/bottom bar effects independently.

### What are the numbers on the left of tracks in Album/Artist details?

Track numbers (`track (disc)` if disc number is present, or `—` if missing).

## Plugins & Search

### Plugin is installed but returns no results?

1. Make sure it is enabled under the matching tab (**Metadata / Lyrics / Cover Sources**) in **Plugin Management**.
2. Check if the plugin requires a Token or API Key in its settings.
3. Check **Settings → Troubleshooting → App Logs** filtered by **Plugin** or **Network**.

### Why did importing a plugin ZIP fail?

Common causes: missing valid `manifest.json`, unsupported `apiVersion`, invalid path structure, or exceeding size limits (5 MB per plugin, 30 MB unzipped total). Exact reasons are shown in the import dialog.

## Batch Operations

### Batch tasks pause in the background and resume when I reopen the app?

Android battery optimization or background restrictions may pause the app. Set Lyrico's battery usage to **Unrestricted / Allow background activity** in Android **App Info → Battery**.

### Many tracks fail halfway through batch matching?

Concurrency may be too high (causing rate limits), or tracks may lack title/artist tags. Lower concurrency and retry, or check **Settings → Task History** for per-track errors.

### ReplayGain calculation fails?

The file may be corrupted, have no valid audio stream, or use an unsupported codec. Check the **Failed** tab in **Settings → Task History**.

## Lyrics & Maintenance

### Verbatim lyrics aren't showing—only line-by-line lyrics?

Select **Verbatim Lyrics** or **Enhanced Verbatim Lyrics** in **Settings → Tag Editing → Lyrics Format**, and ensure the plugin provides word-level timings (plain LRC cannot be upgraded to verbatim).

### How do I convert Traditional Chinese lyrics to Simplified?

For one song, use **Lyrics Options → Simplified / Traditional** in the editor. To convert automatically during search, set **Chinese Text Conversion** to **Traditional to Simplified** under **Settings → Tag Editing**.

### App storage is growing large—how do I clean it?

Mostly cached cover art. Go to **Settings → Data Management → Clear Cache**. This never deletes audio files or tags.

### Where do I report bugs?

- GitHub Issues: [https://github.com/Replica0110/Lyrico/issues](https://github.com/Replica0110/Lyrico/issues)
- Telegram Group: [https://t.me/lyrico_app](https://t.me/lyrico_app)

Attach a diagnostic report or app logs from **Settings → Troubleshooting**.
