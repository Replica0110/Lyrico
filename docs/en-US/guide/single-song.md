# Single Song Editing

Tap any song, or open/share an audio file into Lyrico from another app, to enter the single-song editor.

::: warning Note
Applying search results, changing covers, processing lyrics, or calculating ReplayGain only updates temporary edits on screen. Tap **✓** in the top-right corner to write changes to the audio file; going back discards unsaved edits.
:::

## Editor Sections

Field order and visibility can be customized in **Settings → Tag Editing → Edit Fields** (hiding a field never deletes existing data in the file):

- **Artwork Area**: View, replace, or crop cover art; swipe left/right to switch to artist poster slots.
- **Tag Fields**: Title, artist, album, album artist, year, genre, track number, disc number, composer, lyricist, comment, etc.
- **Lyrics**: View, edit, import/export, convert formats, clean up, or shift timestamps.
- **ReplayGain**: Analyze audio and fill in track gain, track peak, and reference loudness.
- **Custom Tags**: Manage custom tag keys enabled in Edit Fields.
- **Floating Action Menu (Bottom-Right)**: Quick access to Main Search, Search Lyrics, Search Covers, and Playback.

## Searching Metadata, Lyrics & Covers

Open the floating action menu:

1. **Main Search**: Searches using title + artist (or filename if title is empty). Results are grouped by "All" and each plugin tab. Tap a result to inspect details, then tap **Apply** (metadata + lyrics) or **Lyrics Only**.
2. **Search Lyrics / Search Covers**: Uses only enabled plugins with the corresponding capability.

::: tip No results?
Check that at least one plugin is enabled under the matching tab (**Metadata Sources**, **Lyrics Sources**, or **Cover Sources**) in **Settings → Online Search → Plugin Management**, and that required plugin settings (such as tokens) are saved.
:::

## Cover Art & Artist Posters

Tap the cover or **Cover Options** to search covers, pick from local storage, copy from the same album, crop, save, or remove. Long-press any image to open the full-screen viewer.

Swipe left/right on the artwork area to switch to **Artist Posters** (one slot per artist):

- Tap a poster to **Select from Local** (embeds into this song), **Crop**, **Save**, or **Remove** (removes only from this song).
- If an amber unlinked tab appears after editing the artist name, use **Reassign Artist for "..."** in the menu (choose **Swap** or **Replace** if the target artist already has a poster).
- **MP4 / M4A Limitation**: These containers cannot store picture descriptions or types, so they only have a cover slot and no embedded artist poster slots.

## Lyrics Operations

Open **Lyrics Options**:

| Action | Description |
| --- | --- |
| Search Lyrics | Search using enabled lyrics plugins |
| Import / Export | Import UTF-8 text or export as `.ttml` / `.lrc` (skipped if empty) |
| Simplified / Traditional | Convert current lyrics between Simplified and Traditional Chinese |
| Lyrics Offset | Shift timestamps by 100 ms steps or enter `-10000` to `10000` ms (+ delays, - advances) |
| Convert Format | Convert between line-by-line, verbatim, enhanced verbatim, or TTML (line-by-line LRC cannot generate word timings) |
| Clean Up Lyrics | [Automatic readings](./settings/editing.md#automatic-readings), **Sort Lines** (reorder or remove lines at the same timestamp in LRC), **Remove Empty Lines**, or **Remove Non-Lyrics** (by keyword filter rules) |
| View plain lyrics | Select and copy plain text, including the translation and romanization you choose |

## Play Music

Open **Play Music** from the floating menu to hear the track and read your lyrics before saving your edits. You can also start playback from the **⋮** menu on a song in your library. If you previously selected an external player, choose **Lyrico preview** under **Settings → Library → Default player** to use this screen.

Tap a lyric line to hear it again. Tap the progress bar to jump to a specific time, or drag anywhere on it to move backward or forward from the current position. The elapsed time and lyrics update as you drag. Release to seek. After you browse other lines, the preview returns to the current line after about three seconds of inactivity during playback.

During a pause between lines, the previous line stays highlighted until the next one starts. The highlight fades when the last line ends. Romanization and translations follow their own timestamps when available.

Original lyrics, romanization, and translations light up word by word when word timings are available. Lines with a single timestamp light up as a whole. TTML `ttm:agent` attributes and enhanced LRC `v1:` and `v2:` prefixes place duet parts on opposite sides, with group vocals in the center. Overlapping parts light up independently.

The cover, title, and artist appear at the top. After scrolling away, choose **⋮ → Go to current line** to return without seeking. Choose **Keep screen on** to prevent the screen from sleeping during this preview. Closing the preview restores the previous setting.

Tap **⋮ → Lyrics settings** at the top right. Drag the slider to adjust the text size. **Bold** applies to the main lyrics, backing vocals, readings, romanization and translation. Under **Font**, tap **Default**, **Serif** or **Monospace** to preview the system typeface. Some devices use the same fallback glyphs for Chinese or Japanese in different fonts. Readings, romanization and translation have separate switches when present. TTML ruby readings appear above the words. You can scroll through untimed lyrics or play a song without lyrics.

Playback continues when you lock the screen or switch apps. Control the track from Android media controls or a headset. Tap the media notification to return. Going back, choosing **⋮ → End preview**, or removing the app from recent tasks stops playback.

The preview uses Media3 and tries the built-in FFmpeg decoder if Media3 cannot read or decode a track, or if seeking is unavailable on an AAC track. Supported formats include standalone AAC, M4A (AAC or ALAC), APE, MP3, FLAC, Ogg (Vorbis or Opus), WMA, and common WAV encodings.

## ReplayGain

Analyze audio loudness to normalize playback volume:

1. In the **ReplayGain** section, tap **Calculate ReplayGain** (tap again to abort).
2. Track gain, track peak, and reference loudness are filled automatically (overwriting existing values).
3. Tap **✓** to write the tags to the file.

Target loudness (default `-18 LUFS`) and peak type are configured under **Settings → Tag Editing → ReplayGain**. If the Android platform decoder fails, analysis starts over using the same built-in FFmpeg decoder as the built-in preview.

## More Menu

The top-right menu provides **Song Info** (technical details and path), **Share Song**, **Rename File** (filename only), and **Delete Song** (cannot be undone).
