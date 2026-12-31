# Batch Operations

Process multiple songs at once. Except for **Delete** and **Share**, all batch actions run as background tasks.

## Entering Multi-Select Mode

In Songs, Artist detail, or Album detail lists:

- **Long-press** any song to enter multi-select, then tap more songs.
- **Swipe left or right** on a song to select it.
- **Range Selection**: When not in multi-select, swipe the first song to set the **range start**, then swipe another unselected song to select all visible items between them.

Use the top bar to **Select All / Deselect All / Close**, and tap the bottom-right floating button to open the batch menu.

## Batch Matching (Metadata / Lyrics / Covers)

The batch menu provides three separate tasks—**Match Tags**, **Batch Match Lyrics**, and **Batch Match Covers**—following the enabled state and order in each corresponding Plugin Management tab.

1. Choose a matching task.
2. Configure write options: for **Match Tags**, check which fields to write and toggle **Overwrite** per field; for **Lyrics / Covers**, toggle **Overwrite Mode** (on = overwrite existing, off = fill missing only).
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

## Batch Lyrics & ReplayGain

- **Convert Lyrics Format**: Choose the target format and concurrency; tracks without lyrics or word timings (when required) are skipped.
- **Clean Up Lyrics**: Run [Automatic readings](./settings/editing.md#automatic-readings), **Sort Lines**, **Remove Empty Lines**, or [Remove non-lyric content](./settings/editing.md#text-processing) in bulk using the same rules as [Single Song Editing](./single-song.md#lyrics-operations).
- **Calculate ReplayGain**: Analyzes loudness in bulk. Tracks that already have all three ReplayGain fields matching the current target loudness are skipped.

## Export, Delete & Share

- **Export Lyrics / Export Covers**: Save to a single **Target Folder** or each track's **Same Directory as Audio** (`.ttml` for TTML, `.lrc` for other lyrics, `.jpg` for covers).
- **Delete**: Permanently deletes selected local audio files (**cannot be undone**).
- **Share**: Sends selected audio files via the Android share sheet.

## Task History

View background tasks under **Settings → Task History**. Filter by type or status, cancel queued/running tasks, or inspect **Succeeded / Failed / Skipped** tracks per task. Deleting history records does not undo file changes.
