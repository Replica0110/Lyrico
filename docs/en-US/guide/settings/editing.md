# Tag Editing

Path: **Settings → Tag Editing**

## Tag Writing

### Edit Fields

Customize field order and visibility across single-song editing, batch editing, and batch matching:

- Long-press and drag to reorder; toggle switches to show or hide fields (hiding never deletes file tags).
- In the ReplayGain row menu, tap **Manage Fields** to configure its sub-fields.
- Tap Reset in the top bar to restore default layout without affecting audio files.

#### View Songs by Field

Open **View Songs** from any field menu to browse **Filled** and **Unfilled** tracks for that field, with full support for single editing and multi-select batch actions. (Cover art requires reading files; failed reads prompt a retry instead of being misclassified as unfilled.)

#### Custom Tags

Tap **+** in the top-right corner, pick a suggested key or type one (e.g., `SOURCE`, trimmed and uppercased, max 64 chars). You can set an optional display name (for UI only; files still use the raw key). Deleting a custom tag only removes the UI configuration.

### Multi-Artist Separator

Choose the separator used when writing multiple artists (`、` `/` `,` `;`). Independent from [Artist Splitting Rules](./library.md#artist-splitting-rules).

## Lyrics Content

- **Lyrics Format**: Preferred format when searching lyrics: **Line-by-Line**, **Verbatim**, **Enhanced Verbatim**, or **TTML**.
  - TTML preserves agents, song parts, languages, word-level romanization, and Ruby annotations; LRC cannot store TTML-only structures.
- **Romanization / Translation**: Include romanization or translation when fetching lyrics.
- **Keep Translation Only** (requires Translation): Replaces lines with their translation when available, falling back to the original line.
- **Lyrics Content Order**: Drag **Original**, **Romanization**, and **Translation** to set the line order for multi-line LRC timestamps (TTML keeps its own structure). Synced with the lyrics search sheet.

::: tip
Changes to lyrics format, translation, romanization, or order only apply to new searches—they do not modify existing search results or saved files.
:::

## Text Processing

- **Chinese Text Conversion**: Automatically converts fetched text metadata and lyrics (None, Simplified to Traditional, Traditional to Simplified). IDs, numbers, dates, URLs, and covers are unaffected.
- **Non-Lyrics Filter Rules**: Case-insensitive keywords (e.g., `作词：`, `作曲：`, `编曲：`, `来源`) used by "Clean Up Lyrics → Remove Non-Lyrics" to strip credit lines.
- **Remove Empty Lines**: Automatically removes blank lines during lyrics output and cleanup.

## ReplayGain

- **Target Loudness**: Reference loudness for ReplayGain calculation, defaulting to `-18 LUFS` (presets `-23`, `-18`, `-14`, or custom `-60` to `0 LUFS`).
- **Peak Type**: **Sample Peak** (default) or **True Peak** (oversampled).

Changes apply only to future calculations.
