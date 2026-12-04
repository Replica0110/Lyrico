# 插件函数

普通脚本（`scriptType: "script"`，默认）通过全局函数提供回调；ESM（`scriptType: "module"`）通过入口模块的具名导出提供回调，需要 Host API 5，见 [ESM 模块入口](./manifest.md#esm-模块入口-host-api5)。宿主传入 JavaScript 对象，插件应直接返回对象、数组、字符串或 `null`，也可返回完成后得到这些值的 Promise；**切勿对返回值调用 `JSON.stringify()`**。

| 函数 | 对应能力 | 返回值 |
| --- | --- | --- |
| `searchSongs(request)` | `searchSongs` | 歌曲对象数组（或 `{ items / results / songs / data }`） |
| `getLyrics(request)` | `getLyrics` | API 4–5：歌词对象数组；API 1–3：单个歌词对象、字符串或 `null` |
| `searchCovers(request)` | `searchCovers` | 封面对象数组 |

## `searchSongs(request)`

### 请求参数

```json
{
  "keyword": "示例歌曲",
  "page": 1,
  "pageSize": 20,
  "separator": "/",
  "config": { "cover_size": "1200" }
}
```

### 返回结果字段

解析器支持常见键名别名（如 `id`/`songId`/`trackId`、`title`/`name`/`songName`、`artist`/`artists`/`singer`、`album`/`albumName`、`duration`/`durationMs`/`duration_ms`、`date`/`releaseDate`/`release_date`、`trackNumber`/`track_number`、`picUrl`/`coverUrl`/`cover_url`/`artworkUrl`）。`artist` 也支持字符串数组。

推荐在结果中同时提供 `fields`（标准元数据）和 `internal`（私有上下文）：

```javascript
function searchSongs(request) {
  return [{
    id: "12345",
    title: "示例歌曲",
    artist: "示例歌手",
    album: "示例专辑",
    duration: 240000,
    date: "2024-01-01",
    picUrl: "https://cdn.example.com/cover.jpg",
    fields: {
      title: "示例歌曲",
      artist: "示例歌手",
      album: "示例专辑",
      date: "2024-01-01",
      cover_url: "https://cdn.example.com/cover.jpg"
    },
    internal: {
      song_id: "12345",
      lyrics_id: "abc"
    }
  }];
}
```

`fields` 仅接受标准字段名，`internal` 只会原样传回给同一插件的后续请求（详见 [配置与运行时字段](./config-metadata.md)）。

## `getLyrics(request)`

### 请求参数

```json
{
  "song": {
    "id": "12345",
    "title": "示例歌曲",
    "artist": "示例歌手",
    "album": "示例专辑",
    "duration": 240000,
    "fields": { "title": "示例歌曲" },
    "internal": { "lyrics_id": "abc" }
  },
  "page": 1,
  "pageSize": 20,
  "config": {}
}
```

- 如果插件同时声明了 `searchSongs`，宿主会先让用户从 `searchSongs` 选歌，再把选中的 `song`（含 `internal`）传给 `getLyrics`。
- 如果插件仅声明了 `getLyrics`（API 4+），宿主直接用本地歌曲信息调用 `getLyrics` 获取候选列表。

### 返回格式（API 4–5 为数组，无结果返回 `[]`）

每个候选对象必须包含 `type` 和 `tags`（`ti` 标题、`ar` 艺术家、`al` 专辑、`date` 年份）：

#### 1. 原始文本（`raw*` 类型）

```javascript
function getLyrics(request) {
  return [{
    type: "rawPlainLrc",
    tags: { ti: "示例歌曲", ar: "示例歌手", al: "示例专辑", date: "2024" },
    rawPlainLrc: "[00:00.00]第一句歌词\n[00:05.00]第二句歌词"
  }];
}
```

支持的 raw `type` 与对应内容字段名相同：`rawPlainLrc`（普通 LRC）、`rawVerbatimLrc`（逐字 LRC）、`rawEnhancedLrc`（增强型逐字 LRC）、`rawMultiPersonEnhancedLrc`（多人增强 LRC）、`rawTtml`（完整 TTML 文档）。

#### 2. 结构化歌词（`type: "structured"`）

```javascript
function getLyrics(request) {
  return [{
    type: "structured",
    tags: { ti: "歌曲标题", ar: "艺术家", al: "专辑名", date: "2024" },
    original: [
      [0, 2000, [[0, 500, "第一"], [500, 1000, "句"], [1000, 2000, "歌词"]]],
      [2000, 4000, [[2000, 3000, "第二"], [3000, 4000, "句"]]]
    ],
    translated: [
      [0, 2000, "First line"],
      [2000, 4000, "Second line"]
    ],
    romanization: null
  }];
}
```

- **行格式**：`[lineStartMs, lineEndMs, textOrWords, extensions?]`。`original`、`translated`、`romanization` 三轨均支持整行字符串或逐词数组 `[[wordStartMs, wordEndMs, "text"], ...]`。
- **Ruby 注音（API 5）**：`original` 的词可带第 4 个元素 `[[syllableStartMs, syllableEndMs, "注音"], ...]`（缺失边界传 `null`）。
- **TTML 扩展（API 5）**：
  - `original` 行第 4 个元素可传 `{ "ttm:agent": "v1", "itunes:song-part": "Verse", "divBegin": "0", "divEnd": "6000" }`（`divBegin`/`divEnd` 放在该段第一行即可，宿主会自动生成 `itunes:key`）。
  - 顶层可选字段：`agents`（`[{ id, type?, name? }]`）、`metadata`（`[{ name, namespace?, attributes?, text?, children? }]`）、`timing`（`"Word"` / `"Line"`）、`language`、`bodyDur`、`translatedLang`、`romanizationLang`（语言码使用 BCP 47）。
  - 如需完整保留未建模的自定义 XML 节点，请直接返回 `type: "rawTtml"`。

## `searchCovers(request)`

直接按 `keyword`、`page`、`pageSize` 和 `config` 搜索封面，不依赖 `searchSongs`。API 4–5 每个结果需包含 `title`、`artist`、`album`、`date`（或 `year`）和封面 URL（`picUrl`/`coverUrl` 等），平台 `id` 可省略：

```javascript
function searchCovers(request) {
  return [{
    title: "示例歌曲",
    artist: "示例歌手",
    album: "示例专辑",
    year: "2024",
    picUrl: "https://cdn.example.com/cover.jpg"
  }];
}
```

## 错误处理

建议在外部请求和解析处使用 `try...catch`，并通过 `Platform.log.warn` / `Platform.log.error` 记录异常。未捕获的异常会被宿主记录到应用日志并忽略当前调用。
