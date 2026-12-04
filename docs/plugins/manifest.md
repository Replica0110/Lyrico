# Manifest 参考

`manifest.json` 位于插件根目录，用于声明插件身份、版本、入口、能力、配置项及更新地址。

## 字段总览

| 字段 | 类型 | 必填 | 默认值 | 说明 |
| --- | --- | --- | --- | --- |
| `id` | `string` | 是 | - | 插件唯一标识，必须为反向域名格式（如 `com.example.source`） |
| `name` | `string` | 是 | - | 显示名称 |
| `versionCode` | `int` | 是 | - | 版本号（整数，≥ 1，用于版本升级比较） |
| `versionName` | `string` | 是 | - | 展示用的版本名 |
| `apiVersion` | `int` | 是 | - | 插件协议版本（当前支持 `1`–`5`） |
| `minHostApiVersion` | `int` | 否 | `1` | 所需的最低宿主 API 版本（当前最高 `5`） |
| `author` | `string` | 否 | `""` | 作者 |
| `description` | `string` | 否 | `""` | 插件描述 |
| `entry` | `string` | 否 | `"source.js"` | 入口脚本相对路径；`scriptType` 为 `module` 时可为 `.js` / `.mjs` |
| `scriptType` | `"script" \| "module"` | 否 | `"script"` | 执行格式；ESM 需要 Host API5，见 [ESM 模块入口](#esm-模块入口-host-api5) |
| `includeDirs` | `string[]` | 否 | `[]` | 需预拼接的辅助脚本目录列表，仅 `script` 格式可用 |
| `icon` | `string \| null` | 否 | `null` | 图标相对路径（`png`/`jpg`/`jpeg`/`webp`） |
| `capabilities` | `string[]` | 否 | `[]` | 声明的能力：`searchSongs`、`getLyrics`、`searchCovers` |
| `configFields` | `ConfigField[]` | 否 | `[]` | 配置界面字段定义 |
| `i18n` | `object \| null` | 否 | `null` | 多语言资源配置，见 [插件国际化](./i18n.md) |
| `updateUrl` | `string \| null` | 否 | `null` | 插件更新目录的绝对 HTTP/HTTPS 地址 |

## 能力声明（`capabilities`）

插件支持独立声明三项能力（互不互斥，可任意组合；未声明或为空数组时按仅支持 `searchSongs` 处理）：

- `searchSongs`：元数据源（用于单曲主搜索与批量标签匹配）
- `getLyrics`：歌词源（用于独立搜词与批量匹配歌词）
- `searchCovers`：封面源（用于独立搜封面与批量匹配封面）

## ESM 模块入口（Host API5）

使用 ESM 时设置 `scriptType: "module"`、`minHostApiVersion: 5`，并移除 `includeDirs`。`apiVersion` 仍按回调结果协议独立选择：

```json
{
  "id": "com.example.esm",
  "name": "ESM Example",
  "versionCode": 1,
  "versionName": "1.0.0",
  "apiVersion": 5,
  "minHostApiVersion": 5,
  "scriptType": "module",
  "entry": "source.mjs",
  "capabilities": ["searchSongs"]
}
```

```javascript
// lib/keyword.js
export const normalizeKeyword = value => value.trim();
```

```javascript
// source.mjs
import { normalizeKeyword } from "./lib/keyword.js";

export function searchSongs(request) {
  const keyword = normalizeKeyword(request.keyword);
  Platform.log.debug("ESM", keyword);
  return [];
}
```

- 入口通过具名导出提供回调，默认导出对象和同名全局函数不会被调用。`Platform` 等全局宿主 API 仍可使用，模块局部变量不会成为全局变量。
- 静态导入与动态 `import()` 均须以 `./` 或 `../` 开头，写出 `.js` / `.mjs` 扩展名；解析符号链接后的路径必须位于插件根目录内。每个模块最多 1 MiB，整个插件沿用安装大小限制。
- 同一规范化模块在一个运行时中只初始化一次，支持循环依赖与重导出。`import.meta.url` 为路径经过 URL 编码的 `lyrico-plugin:/...` 标识；入口的 `import.meta.main` 为 `true`，依赖为 `false`。
- 支持顶层 await 和 Promise 回调结果，初始化或结果完成后才继续调用、序列化；拒绝会传播原因与堆栈。仅驱动 QuickJS 微任务，`Platform.http` 仍为同步，不提供定时器或原生异步 I/O；队列为空但 Promise 仍挂起时会报错。
- 不支持 import attributes、JSON/C 模块、网络模块、裸包名或 Node.js `require`；第三方依赖需预先转换为本地 ESM 随包分发。

省略 `scriptType` 时继续使用原有脚本拼接、`include()` 和全局回调。执行限制及取消后的实例处理见 [运行时限制与取消](./overview.md#_4-运行时限制与取消)。

## 配置项（`configFields`）

宿主根据 `configFields` 自动生成配置界面，并将保存的值通过 `request.config` 传入插件。

| 字段 | 类型 | 必填 | 默认值 | 说明 |
| --- | --- | --- | --- | --- |
| `key` | `string` | 是 | - | 配置键名，在 JS 中通过 `request.config[key]` 读取 |
| `title` | `string` | 是 | - | 界面显示标题 |
| `summary` | `string` | 否 | `null` | 标题下方的说明文字 |
| `group` | `string` | 否 | `""` | 分组名，同组字段归入同一张卡片；为空时归入“基础”组 |
| `type` | `string` | 是 | - | 控件类型：`text` / `password` / `number` / `switch` / `dropdown` / `textarea` / `markdown` |
| `required` | `boolean` | 否 | `false` | 是否必填 |
| `defaultValue` | `string` | 否 | `""` | 默认值（`markdown` 类型将其作为正文渲染，不写入 `config`） |
| `options` | `Option[]` | 否 | `[]` | 仅 `dropdown` 需要，每项包含 `value`、`label` 和可选的 `summary` |
| `dependency` | `Dependency` | 否 | `null` | 条件显示规则，满足时才在界面渲染 |

### 控件类型示例

```json
[
  {
    "key": "help",
    "title": "使用说明",
    "type": "markdown",
    "defaultValue": "请先前往控制台获取 **API Key**。"
  },
  {
    "key": "api_key",
    "title": "API Key",
    "group": "鉴权",
    "type": "password",
    "required": true
  },
  {
    "key": "use_proxy",
    "title": "启用代理",
    "group": "网络",
    "type": "switch",
    "defaultValue": "false"
  },
  {
    "key": "proxy_url",
    "title": "代理地址",
    "group": "网络",
    "type": "text",
    "dependency": { "match": { "key": "use_proxy", "value": "true" } }
  },
  {
    "key": "cover_size",
    "title": "封面尺寸",
    "group": "偏好",
    "type": "dropdown",
    "defaultValue": "800",
    "options": [
      { "value": "300", "label": "300 × 300", "summary": "省流量" },
      { "value": "800", "label": "800 × 800" }
    ]
  }
]
```

### 条件可见规则（`dependency`）

支持四种规则：

- `match`：`{ "match": { "key": "use_proxy", "value": "true" } }`
- `and`：`{ "and": { "conditions": [ ... ] } }`
- `or`：`{ "or": { "conditions": [ ... ] } }`
- `not`：`{ "not": { "condition": { ... } } }`

## 在线目录与更新格式

在线订阅源和 `updateUrl` 均指向如下格式的 JSON（单个插件也使用 `plugins` 数组）：

```json
{
  "schemaVersion": 1,
  "plugins": [
    {
      "id": "com.example.music",
      "name": "Music",
      "versionCode": 2,
      "versionName": "1.1.0",
      "apiVersion": 5,
      "minHostApiVersion": 4,
      "downloadUrl": "./com.example.music-1.1.0.zip",
      "sha256": "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
      "size": 123456,
      "changelog": "## 1.1.0\n\n- 修复搜索结果缺失问题"
    }
  ]
}
```

- `downloadUrl` 可使用相对路径（基于目录响应 URL 解析），在线包必须只包含**单个**匹配的插件。
- `changelog`（Markdown）和 `minHostApiVersion`（默认 `1`）可选，其余字段必填；包内 `manifest.json` 的 ID、版本号和 API 要求必须与目录一致。
- `updateUrl` 必须为绝对 HTTP/HTTPS 地址（不允许内嵌账号密码或 `#` 片段）。
