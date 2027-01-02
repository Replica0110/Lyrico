# Audio Folder Management

Manage scanned music folders and external artist posters under **Settings → Library Management**.

## Folder Management

Open **Settings → Library Management → Audio Folders**, which contains **Folders** (directory tree) and **Songs** tabs.

- **Add Folder**: At the top level, tap the add button in the top-right corner and grant folder access. Scanning starts automatically. Enable [Skip Audio Under 60 Seconds](./settings/library.md#file-scanning) to ignore short clips.
- **Browse Subfolders**: Tap folder cards to drill down, and use the breadcrumb bar or system Back button to go up.
- Open a folder and switch to **Songs**. If the list contains songs, tap [**Sort**](./browsing.md#sorting-and-local-search) in the top bar. This leaves the main library order unchanged.
- **Refresh Folder**: Re-scan a folder after adding/deleting files externally or editing tags with another app.
- **Hide / Show Folder**: Hides songs in that folder and its subfolders from lists and search while keeping files and database records intact.
- **Remove Folder**: Removes the folder and its database records from Lyrico **without deleting any local audio files**.

| Action | Local Files | Library Records | Visible in Lists |
| --- | --- | --- | --- |
| Hide Folder | Kept | Kept | No (can be shown again) |
| Remove Folder | Kept | Removed | No (must re-add to scan) |

::: tip Access errors on some files?
If the system revoked folder permissions or a directory was moved, remove the affected folder here and add it again.
:::

## Artist Posters

Lyrico prefers **embedded posters** inside audio files when displaying artist artwork. If an artist has no embedded poster, Lyrico looks up files by **artist name** in the **Artist Poster Folder**.

Configure this under **Settings → Library Management → Artist Poster Folder**. Only one poster folder can be active at a time, and Lyrico **only reads top-level files (no subfolders)**.

### Supported Formats and Naming Rules

Supports `JPG`, `JPEG`, `PNG`, `WebP`, and `MP4` (shows first frame, playable in viewer, cannot be cropped):

| Filename Example | Matching Rule |
| --- | --- |
| `Jay Chou.jpg` | Exact artist name match (takes priority over suffixed variants) |
| `Jay Chou_live.jpg` | Artist name followed by `_` and any suffix |
| `AC_DC.jpg` / `AC-DC.jpg` / `AC／DC.jpg` / `ACDC.jpg` | Replacements for illegal filename characters (`\ / : * ? " < > \|`) |

### Folder and File Actions

- **Top-right ⋮ menu**: View naming rules, check folder details (including how many posters match artists in your library), refresh, change folder, or remove folder.
- **Tap a poster card**: View full-screen, jump to artist detail, rename file (changes artist matching), crop image, or delete file (cannot be undone).

### Comparison of Removal & Export Actions

| Action | Location | Effect |
| --- | --- | --- |
| Remove Folder | Poster Folder ⋮ | Stops using the folder; keeps all files |
| Remove Artist Poster | Artists list / detail page | Deletes embedded posters **and** the matching file in the poster folder |
| Export Embedded Poster to Folder | Artist detail page | Saves embedded posters to the poster folder by artist name (overwrites same-name files) |
