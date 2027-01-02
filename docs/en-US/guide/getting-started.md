# Getting Started

Follow these steps to install Lyrico, grant storage access, and scan your music folders.

## 1. Download and Install

Download the APK matching your device architecture from [GitHub Releases](https://github.com/Replica0110/Lyrico/releases):

- `arm64-v8a`: Recommended for almost all modern Android devices.
- `armeabi-v7a`: Only for older 32-bit ARM devices.

APK filenames follow `Lyrico-<version>-<commit>-<ABI>.apk` (debug builds include `-debug`).

## 2. Grant Permissions

On first launch, Lyrico requests:

- **Music and audio** (Required): To scan, read, and write local audio files.
- **Notifications** (Optional on Android 13+): To show progress for background batch tasks.

If you denied a permission by mistake, re-enable it in system **Settings → Apps → Lyrico → Permissions**. On Android 11+, you can also grant **All files access** under **Settings → Library Management** if needed for restricted folders.

## 3. Add Music Folders

Lyrico does not scan your entire device automatically—you choose which folders to manage:

1. On the **Songs** tab, tap **Add Folder** (you can add more later in **Settings → Library Management → Audio Folders**).
2. Select your music folder in the system picker and tap **Use this folder**.
3. Wait for the scan to finish. Large libraries may take a few minutes on the first scan.

## 4. Edit Your First Song

1. Tap any song in the **Songs** list to open the editor.
2. Modify any field (such as title or artist).
3. Tap **✓** in the top-right corner to write the changes to the file. The editor closes after a successful save.

## 5. Install a Search Plugin

Lyrico has no built-in online search. To search for metadata, lyrics, or covers:

1. Download a plugin `.zip` from [Lyrico-Plugins](https://github.com/Replica0110/Lyrico-Plugins), or copy an online subscription URL.
2. Go to **Settings → Online Search → Plugin Management** and tap the import button in the top-right corner.
3. After installing, switch on the plugin under the **Metadata Sources**, **Lyrics Sources**, or **Cover Sources** tabs.

See [Using Plugins](./plugins.md) for details.
