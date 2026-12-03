# 配置与运行时字段

本页说明插件与 Lyrico 宿主之间的三类数据传递：`request.config`（配置传入）、`fields`（标准元数据返回）与 `internal`（私有上下文回传）。

## 1. 用户配置注入（`request.config`）

用户在插件配置页保存的选项，每次调用插件函数时通过 `request.config` 传入：

```json
{
  "keyword": "晴天 周杰伦",
  "page": 1,
  "pageSize": 20,
  "config": {
    "api_key": "abc123",
    "lyrics_source": "official"
  }
}
```

- `request.config` 中的值**全都是 `string` 类型**，包括 `switch`（`"true"` / `"false"`）和 `number`（`"15"`）。
- `type: "markdown"` 的展示项不会出现在 `config` 中。
- 因 `dependency` 隐藏的配置项仍会保留上次保存的值（或默认值）并传入 `config`。

## 2. 标准元数据字段（`fields`）

在 `searchSongs` 返回结果中，通过 `fields` 返回可展示、可写入音频标签的标准元数据。未在下面列出的键会被忽略并在调试日志产生 warning：

| key | 含义 | 示例值 |
| --- | --- | --- |
| `title` | 歌曲标题 | `"晴天"` |
| `artist` | 艺术家 | `"周杰伦"` |
| `album` | 专辑名称 | `"叶惠美"` |
| `album_artist` | 专辑艺术家 | `"周杰伦"` |
| `genre` | 流派 | `"Pop"` |
| `date` | 发行日期 | `"2003-07-31"` |
| `track_number` | 音轨号 | `"3"` |
| `disc_number` | 碟片号 | `"1"` |
| `composer` | 作曲 | `"周杰伦"` |
| `lyricist` | 作词 | `"方文山"` |
| `comment` | 备注 | `"..."` |
| `lyrics` | 歌词（LRC 文本） | `"[00:00.00]晴天\n..."` |
| `cover_url` | 封面图片 URL | `"https://..."` |
| `language` | 语言 | `"Chinese"` |
| `copyright` | 版权信息 | `"© 2003 JVR Music"` |
| `rating` | 评分（0–100） | `"85"` |
| `replaygain_track_gain` | 音轨增益（dB） | `"-8.50 dB"` |
| `replaygain_track_peak` | 音轨峰值 | `"0.98"` |
| `replaygain_album_gain` | 专辑增益（dB） | `"-7.20 dB"` |
| `replaygain_album_peak` | 专辑峰值 | `"0.95"` |
| `replaygain_reference_loudness` | 参考响度（LUFS） | `"-14.00 LUFS"` |

::: tip
平台歌曲 ID、hash、cookie、token 等不应放入 `fields`，请放入 `internal`。
:::

## 3. 插件私有上下文（`internal`）

`internal` 用于保存供**同一个插件**在后续请求（如从 `searchSongs` 选曲后调用 `getLyrics`）使用的私有信息。宿主不会向用户展示、不会写入音频标签，也不会传给其他插件。

```json
{
  "id": "12345",
  "title": "晴天",
  "fields": { "title": "晴天" },
  "internal": {
    "song_id": "12345",
    "lyrics_id": "abc"
  }
}
```

后续调用 `getLyrics(request)` 时，可通过 `request.song.internal.lyrics_id` 原样取回。

**约束**：单个 key ≤ `64` 字符，单个 value ≤ `4096` 字符，最多保留 `64` 条，超出部分静默丢弃。

## 4. 宿主写入策略

`fields` 中的值是否写入音频文件、是仅补充缺失还是覆盖已有内容，由用户在单曲应用或批量匹配配置中自行控制，插件无需也无法干预。
