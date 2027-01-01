# Batch Operations

Process multiple songs at once. Except for **Delete** and **Share**, all batch actions run as background tasks.

## Entering Multi-Select Mode

In Songs, Artist detail, or Album detail lists:

- **Long-press** any song to enter multi-select, then tap more songs.
- **Swipe left or right** on a song to select it.
- **Range Selection**: When not in multi-select, swipe the first song to set the **range start**, then swipe another unselected song to select all visible items between them.

Use the top bar to **Select All / Deselect All / Close**, and tap the bottom-right floating button to open the batch menu.

## Batch Matching (Metadata / Lyrics / Covers)

The batch menu offers **Match metadata**, **Match lyrics**, and **Match cover**. Each task uses the enabled sources in the order shown on the corresponding Plugin Management tab.

1. Choose a matching task.
2. In **Match metadata**, select the fields to write and set **Overwrite** for each one. With **Overwrite mode** off, **Match lyrics** skips tracks with lyrics and **Match cover** skips tracks with cover art. Turn it on to replace the corresponding content.
3. Adjust **Concurrency** (higher is faster, but more likely to hit rate limits; lower it if many requests fail).
4. Enable **Match by Filename** if you want to ignore existing tags and search using filenames.
5. Confirm to start, and track progress in the dialog or **Settings → Task History**.

## Batch Edit Tags

Write the same field values to multiple songs at once (only fields enabled for batch editing in [Edit Fields](./settings/editing.md#edit-fields) are shown).

1. Select **Edit Tags** and fill in values on the **Configure** tab.
2. Switch to **Preview (N)** to verify the affected songs, then tap **✓** to write.

Each field has three states:

| State | UI Display | Result |
| --- | --- | --- |
| Keep existing | Shows `<keep>` with **(Unchanged)** | Skips this field; preserves existing values |
| Clear field | Empty input (or tap **✕** on a single-line field) | Clears this tag on all selected songs |
| Write new value | Entered text | Overwrites this tag on all selected songs |

- **Pick from Selected Songs**: Tap the list icon next to a field to reuse existing deduplicated values from the selection.
- **Covers & Custom Tags**: Tap the cover area to pick from local storage, selected songs, or the same album; use the bottom-right menu to add custom tags or adjust visible fields.

## Batch Rename Files

Renames audio files on disk while keeping their extensions (**does not modify internal tags**).

1. Select **Rename** and enter a pattern such as `@2 - @1`.
2. Open **Character Mapping** if you need to replace characters like `/ : *`.
3. Check the **Preview** tab and tap **Rename** to execute.

Placeholders: `@1` Title, `@2` Artist, `@3` Album Artist, `@4` Album, `@5` Track Number, `@6` Disc Number, `@7` Year, `@8` Genre. Duplicate generated names automatically receive `(1)`, `(2)` suffixes.

## Batch Import Lyrics

1. Select tracks and tap **Import Lyrics** in the batch menu.
2. **Lyrics folder** defaults to **Audio folder**. Choose **Specified folder** if you keep all lyrics in one place.
3. Tracks with embedded lyrics are skipped by default. Enable **Overwrite mode** to replace them.
4. Tap **Import**, or tap **Choose folder** and select the lyrics folder. Lyrico embeds the lyrics in the audio files and keeps the original lyrics files.

Lyrico matches the current audio filename, ignoring case and the final extension. For example, `01.Live.flac` matches `01.Live.lrc` or `01.Live.ttml`. It searches only the immediate folder and skips tracks with no match, multiple matches, or empty or unchanged lyrics. Lyrics files must use UTF-8 and be no larger than 2 MiB.

If the audio filename is unavailable or the folder is still loading, the task marks the track as failed and leaves its lyrics unchanged. Try again once the filename and folder contents are available.

## Batch Lyrics & ReplayGain

- **Convert Lyrics Format**: Choose the target format and concurrency; tracks without lyrics or word timings (when required) are skipped.
- **Clean Up Lyrics**: Run [Automatic readings](./settings/editing.md#automatic-readings), **Sort Lines**, **Remove Empty Lines**, or [Remove non-lyric content](./settings/editing.md#text-processing) in bulk using the same rules as [Single Song Editing](./single-song.md#lyrics-operations).
- **Calculate ReplayGain**: Analyzes loudness in bulk. Tracks that already have all three ReplayGain fields matching the current target loudness are skipped.

## Export, Delete & Share

- **Export Lyrics / Export Covers**: Save to a single **Specified folder** or each track’s **Audio folder** (`.ttml` for TTML, `.lrc` for other lyrics, `.jpg` for covers).
- **Delete**: Permanently deletes selected local audio files (**cannot be undone**).
- **Share**: Sends selected audio files via the Android share sheet.

## Task History

View background tasks under **Settings → Task History**. Filter by type or status, cancel queued/running tasks, or inspect **Succeeded / Failed / Skipped** tracks per task. Deleting history records does not undo file changes.
