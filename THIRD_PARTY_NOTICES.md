# Third-Party Notices

This file lists third-party source components that are vendored in this repository or built into the app outside the ordinary Gradle dependency metadata.

Gradle and Android dependencies are shown in the app's open-source licenses screen, generated with AboutLibraries.

| Component | Usage | License | Notice |
| --- | --- | --- | --- |
| [Miuix Glass](https://github.com/compose-miuix-ui/miuix/tree/5c732e1181e5d7d1d19b36fcd1c93fdc6cc5014e/miuix-glass) | Search field, scrollable source tabs and FAB menu items adapted from GlassSearchOverlay.kt, GlassTabRow.kt and GlassPopup.kt | Apache-2.0 | Copyright 2026, compose-miuix-ui contributors. See [LICENSE](https://github.com/compose-miuix-ui/miuix/blob/5c732e1181e5d7d1d19b36fcd1c93fdc6cc5014e/LICENSE). |
| [quickjs-ng](https://github.com/quickjs-ng/quickjs) | Embedded JavaScript runtime for source plugins | MIT | See [LICENSE](https://github.com/quickjs-ng/quickjs/blob/0fdea21ff1090084e91dad812b343d92e79ba9d9/LICENSE). |
| [TagLib](https://github.com/taglib/taglib) | Native audio metadata reader/writer used by `lyrico-audiotag` | LGPL-2.1 or MPL-1.1 | See [COPYING.LGPL](https://github.com/taglib/taglib/blob/a27dca557e85db1e23de33d2118cde87c8f32770/COPYING.LGPL) and [COPYING.MPL](https://github.com/taglib/taglib/blob/a27dca557e85db1e23de33d2118cde87c8f32770/COPYING.MPL). |
| [libebur128](https://github.com/jiixyj/libebur128) | EBU R128 loudness measurement | MIT | See [COPYING](https://github.com/jiixyj/libebur128/blob/v1.2.6/COPYING). |
| [FFmpeg](https://github.com/FFmpeg/FFmpeg) | Fallback audio decoding for lyrics previews and ReplayGain analysis | LGPL-2.1-or-later | See [COPYING.LGPLv2.1](https://github.com/FFmpeg/FFmpeg/blob/239f2c733de417201d7ad3b3b8b0d9b63285b2b1/COPYING.LGPLv2.1). GPL and nonfree components are disabled. |
| [IPADIC](https://github.com/taku910/mecab/tree/61b90ba6e669dc2d7d533d4a80d206f3b31d52b1/mecab-ipadic) | Offline Japanese readings and connection costs | IPADIC | [COPYING](https://github.com/taku910/mecab/blob/61b90ba6e669dc2d7d533d4a80d206f3b31d52b1/mecab-ipadic/COPYING) |
| [ToJyutping](https://github.com/CanCLID/ToJyutping) | Offline Cantonese readings | BSD-2-Clause | [LICENSE](https://github.com/CanCLID/ToJyutping/blob/3.2.0/LICENSE) |
| [Unihan](https://github.com/unicode-org/unicodetools/tree/243a758f24ad7d9a900235c580d3ac97de8668e8/unicodetools/data/ucd/17.0.0/Unihan) | Aligning Japanese readings with timed kanji | Unicode-3.0 | [Unicode license](https://www.unicode.org/license.txt) |

FFmpeg is pinned by the Git submodule and built from source using
`lyrico-app/src/main/cpp/build-ffmpeg.sh`. Source, build configuration and JNI wrapper
are available in this repository. The LGPL also applies when distributing the linked
native library; retain its license and provide the source and relinking materials required
by the license with binary releases.
