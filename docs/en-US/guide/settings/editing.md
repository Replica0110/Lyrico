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

Choose the separator used when writing multiple artists (`、` `/` `,` `;`). Independent from [Artist Splitting Rules](./library.md#artist-management).

## Lyrics Content

- **Lyrics Format**: Preferred format when searching lyrics: **Line-by-Line**, **Verbatim**, **Enhanced Verbatim**, or **TTML**.
  - TTML preserves agents, song parts, languages, word-level romanization, and Ruby annotations; LRC cannot store TTML-only structures.
- **Romanization / Translation** control whether to keep readings and translations supplied by the lyrics source. Automatic readings still work with **Romanization** turned off.
- **Keep Translation Only** (requires Translation): Replaces lines with their translation when available, falling back to the original line.
- **Lyrics Content Order**: Drag **Original**, **Romanization**, and **Translation** to set the line order for multi-line LRC timestamps (TTML keeps its own structure). Synced with the lyrics search sheet.

::: tip
Changing the lyrics format, translation, romanization, or line order updates the current search preview. Saved files stay unchanged.
:::

### Automatic readings

Open **Dictionaries** and import an LPD2 dictionary (`.lpd`) for your language or a ZIP containing only that file. You can also download either format from a trusted HTTPS link. A successful installation replaces the previous dictionary for that language.

Tap an installed dictionary to check its version, language, entry count, file format and size. From **Dictionary info**, you can read the license or delete the dictionary. Deleting a dictionary keeps your custom readings. Settings backups include global overrides. Install the dictionaries separately after restoring a backup.

- Install the dictionary and turn on **Generate readings on match** for search and batch matching. Generation is off by default.
- **Only if absent** checks reading lines and Ruby separately and skips each kind already present. **Fill gaps** keeps existing readings and adds missing lines or Ruby. Choose **Replace** to change the reading style. If the dictionary has no reading for a kanji, the existing Ruby on its timed span and the full reading line are preserved.
- For saved lyrics, select **Clean Up Lyrics → Automatic readings**. In the single-song editor, select the Japanese reading style, add any temporary readings and review the result before saving. Batch processing writes to the selected songs.
- Auto checks language tags and text. It skips ambiguous lyrics. Select Cantonese manually when needed, since traditional characters alone cannot identify the language.
- Both Japanese reading lines and Ruby use the selected romaji, hiragana, or katakana style. Cantonese supports Jyutping with or without tones. TTML can use separate lines, Ruby, or both. LRC uses separate lines.
- Japanese romaji covers both kanji and kana, including verb endings and particles. Combinations such as ちゃ receive one reading. Hiragana and katakana Ruby primarily annotate kanji.
- With **Ruby** alone and a kana reading style, lyrics written entirely in kana usually need no extra line. **Replace** clears old romaji on those kana and removes reading lines that match the original kana, the dictionary reading or its romanization. A custom reading that changes the pronunciation still gets a separate line. To convert the full line, choose reading lines or both outputs.
- Romaji and Jyutping use separate Ruby annotations for individually timed characters. Readings that share a timestamp are separated by spaces when they can be split reliably. For line-timed lyrics, character times are estimated from their positions. Indivisible readings stay together. If a reading cannot be aligned across timestamps, the original timing is preserved and a separate reading line is used when needed.

## Text Processing

- **Chinese Text Conversion**: Automatically converts fetched text metadata and lyrics (None, Simplified to Traditional, Traditional to Simplified). IDs, numbers, dates, URLs, and covers are unaffected.
- **Non-Lyrics Filter Rules**: Case-insensitive keywords (e.g., `作词：`, `作曲：`, `编曲：`, `来源`) used by "Clean Up Lyrics → Remove Non-Lyrics" to strip credit lines.
- **Remove Empty Lines**: Automatically removes blank lines during lyrics output and cleanup.

## ReplayGain

- **Target Loudness**: Reference loudness for ReplayGain calculation, defaulting to `-18 LUFS` (presets `-23`, `-18`, `-14`, or custom `-60` to `0 LUFS`).
- **Peak Type**: **Sample Peak** (default) or **True Peak** (oversampled).

Changes apply only to future calculations.
