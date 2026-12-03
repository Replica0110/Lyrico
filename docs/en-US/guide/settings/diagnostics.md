# Troubleshooting

Path: **Settings → Troubleshooting**

## Logs & Diagnostics

- **App Logs**: Captures crashes, tag I/O, batch tasks, database, network, and plugin execution. Filter by level (DEBUG / INFO / WARN / ERROR) or category, copy entries, or export log files. Retention defaults to **7 days** (None, 7 days, 30 days, 90 days, Forever).
- **Diagnostics**: Record a reproduction session for bug reports:
  1. Start recording.
  2. Reproduce the issue in the app.
  3. Return here and stop recording.
  4. Preview and export/share the report.

## Library Maintenance

- **Rebuild Library Index**: Rebuilds artist and album associations from existing database records without re-scanning files or modifying tags.
- **Reset Library**: Clears all song records, scanned folder entries, and indexes (**local audio files are kept**). You will need to add folders again afterward.
