# Single Song Editing

Tap any song, or open/share an audio file into Lyrico from another app, to enter the single-song editor.

::: warning Note
After applying search results, changing the cover, processing lyrics, or calculating ReplayGain, tap **✓** in the top-right corner to write your changes to the audio file.

If you have unsaved changes, the toolbar back button and Android’s Back action both show a prompt. Choose **Keep editing** or dismiss the prompt to keep your edits. Choose **Discard changes** to leave without saving. Reverting all changes lets you leave without a prompt.
:::

## Editor Sections

Field order and visibility can be customized in **Settings → Tag Editing → Edit Fields** (hiding a field never deletes existing data in the file):

- **Artwork Area**: View, replace, or crop cover art; swipe left/right to switch to artist poster slots.
- **Tag Fields**: Title, artist, album, album artist, year, genre, track number, disc number, composer, lyricist, comment, etc.
- **Lyrics**: View, edit, import/export, convert formats, clean up, or shift timestamps.
- **ReplayGain**: Analyze audio and fill in track gain, track peak, and reference loudness.
- **Custom Tags**: Manage custom tag keys enabled in Edit Fields.
- **Floating Action Menu (Bottom-Right)**: Quick access to Main Search, Search Lyrics, Search Covers, and Playback.

If Lyrico cannot read the audio filename, choose **Specified folder** and confirm the filename when exporting lyrics or cover art. **Audio folder** uses the audio filename to name the exported file.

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
| Clean Up Lyrics | [Automatic readings](./settings/editing.md#automatic-readings), **Sort Lines** (reorder or remove lines at the same timestamp in LRC), **Remove Empty Lines**, or [Remove non-lyric content](./settings/editing.md#text-processing) (remove lines containing a checked keyword) |
| View plain lyrics | Select and copy plain text, including the translation and romanization you choose |

## Play Music

Choose **Play Music** from the editor’s floating menu or a song’s **⋮** menu to preview your edits before saving. If an external player opens, select **Lyrico preview** under **Settings → Library → Default player**.

- Synced lyrics light up as the song plays. Tap a line to play from there, or tap or drag the progress bar to seek.
- After scrolling, choose **⋮ → Go to current line** to resume following the lyrics without seeking.
- Open **⋮ → Lyrics settings** to change the text size, font, or weight and toggle readings, romanization, and translations.
- Playback continues when you lock the screen or switch apps. Go back or choose **⋮ → End preview** to stop.

## ReplayGain

Analyze audio loudness to normalize playback volume:

1. In the **ReplayGain** section, tap **Calculate ReplayGain** (tap again to abort).
2. Track gain, track peak, and reference loudness are filled automatically (overwriting existing values).
3. Tap **✓** to write the tags to the file.

Target loudness (default `-18 LUFS`) and peak type are configured under **Settings → Tag Editing → ReplayGain**. If the Android platform decoder fails, analysis starts over using the same built-in FFmpeg decoder as the built-in preview.

## File info

Tap **ⓘ File info** to the left of **✓** in the toolbar to see the file name, path, size, audio format, duration, bitrate, sample rate, channels, and modification time. Use the copy button next to the file name or path to copy the full value. Details that an external app does not provide, such as the path, are omitted.

To view song tags, share, rename, or delete the file, open the [song menu in the library](./browsing.md#song-menu-and-playback).
