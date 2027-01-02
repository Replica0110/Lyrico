# User Guide

Lyrico is an open-source local music tag and lyrics manager for Android. Tapping a song opens the tag editor by default, not a music player.

## Getting Started Order

1. [Getting Started](./getting-started.md) — Install, grant permissions, and add music folders
2. [Browsing Your Library](./browsing.md) — View songs, artists, albums, and local search
3. [Single Song Editing](./single-song.md) — Edit tags, search lyrics/covers, and calculate ReplayGain
4. [Batch Operations](./batch.md) — Multi-select tracks to match, edit, or rename in bulk
5. [Using Plugins](./plugins.md) — Import, enable, and configure online search plugins

## Quick Lookup

| What you want to do | Where to look |
| --- | --- |
| Add, refresh, hide, or remove music folders | [Audio Folder Management](./library.md#folder-management) |
| Edit a single song's tags, cover, or lyrics | [Single Song Editing](./single-song.md) |
| Match info or edit tags for multiple songs at once | [Batch Operations](./batch.md) |
| Embed matching lyrics files in multiple tracks | [Batch Import Lyrics](./batch.md#batch-import-lyrics) |
| Batch rename audio files by tag rules | [Batch Operations - Rename Files](./batch.md#batch-rename-files) |
| Manage artist posters | [Audio Folder Management - Artist Posters](./library.md#artist-posters) |
| Change lyrics format, translation, romanization, or line order | [Tag Editing Settings](./settings/editing.md#lyrics-content) |
| Install or subscribe to online search plugins | [Using Plugins](./plugins.md) |
| Configure a proxy, adjust network timeouts, or check for app updates | [Network Settings](./settings/network.md) |
| Inspect failed tasks or export logs | [Task History](./settings/maintenance.md) / [Troubleshooting](./settings/diagnostics.md) |
| Integrate external music players with Lyrico | [External Editing Integration](./external-edit.md) |

## Before You Edit

- **Single song edits require manual saving**: Tap **✓** in the top-right corner to write changes to the audio file. If you go back with unsaved changes, Lyrico asks whether to discard them.
- **Batch tasks modify files directly**: Batch matching, tag editing, renaming, lyrics processing, and ReplayGain modify selected files immediately. Always check the preview and selection first.
- **Deleting files cannot be undone**: **Delete** removes the local audio file permanently. **Remove Folder** only removes the folder record from Lyrico without deleting files.
