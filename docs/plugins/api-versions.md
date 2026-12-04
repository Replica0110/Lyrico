# API 版本沿革与排障

## 区分两个版本字段

`manifest.json` 中的两个版本字段相互独立，不要混淆：

| 字段 | 当前最高 | 控制范围 |
| --- | --- | --- |
| `apiVersion` | `5` | 插件回调（`searchSongs` / `getLyrics` / `searchCovers`）的入参与返回协议 |
| `minHostApiVersion` | `5` | 脚本调用的 `Platform.*` 宿主函数集合与脚本执行格式 |

例如：使用了 API 5 歌词扩展、但只用到 `Platform.http` 的插件，应写 `"apiVersion": 5, "minHostApiVersion": 1`。声明高于宿主支持上限的插件会在安装时被拒绝。

脚本中可通过 `Platform.runtime.getInfo()` 检查当前宿主环境：

```javascript
const info = Platform.runtime.getInfo();
// info.pluginApiVersion, info.hostApiVersion, info.supportedHostApis
```

## 协议版本变化速览

| 版本 | 核心变化 |
| --- | --- |
| **API 1** | 基础回调契约：`searchSongs`、`getLyrics`（返回单个结果或 `null`）、`searchCovers`；基础 `Platform.*` 能力。 |
| **API 2** | 回调协议不变；**Host API 2** 新增 `Platform.base64.encodeUrlText` / `decodeUrlText` / `encodeUrlBytes` / `decodeUrlBytes` / `toUrl` / `fromUrl`。 |
| **API 3** | 回调协议不变；**Host API 3** 新增插件私有缓存 `Platform.cache`（`get` / `set` / `remove` / `clear`），按插件 ID 隔离，仅存字符串。 |
| **API 4** | `getLyrics` 改为返回候选数组 `LyricsResult[]`（每项需含 `tags.ti/ar/al/date`），支持独立分页；`searchCovers` 结果需含 `title/artist/album/date` 和封面 URL（可省略 `id`）。**Host API 4** 新增 `Platform.i18n` 国际化支持。 |
| **API 5** | 扩展 `structured` 歌词载荷：支持逐词 `romanization`、行级扩展属性、`agents`、`metadata`、`timing`、`language`、`bodyDur` 和多音节 Ruby 注音（详见 [插件函数](./plugin-functions.md)）。**Host API 5** 新增 `scriptType: "module"` 原生 ESM 执行格式（详见 [Manifest 的 ESM 说明](./manifest.md#esm-模块入口-host-api5)）。 |

## 升级指南

### API 3 → API 4

1. `apiVersion` 改为 `4`，按实际实现填写 `capabilities`。
2. `getLyrics` 改为返回数组（无结果返回 `[]`），每项补齐 `tags.ti`、`tags.ar`、`tags.al`、`tags.date`。
3. `searchCovers` 每项补齐 `title`、`artist`、`album`、`date` 和封面 URL。
4. **直接返回 JS 对象/数组，不要调用 `JSON.stringify`**。

### API 4 → API 5

1. `apiVersion` 改为 `5`，保留 API 4 的候选数组和 `tags`。
2. 按需在 `structured` 歌词中补充 `agents`、`metadata`、`timing`、`language`、`bodyDur`、逐词音译或 Ruby 注音。
3. `minHostApiVersion` 按实际宿主需求填写（1–5）；国际化需要 Host API4，ESM 需要 Host API5。仅使用 API5 歌词协议不要求 Host API5。

## 常见报错排查

建议先用 [plugin-devkit](./debugging.md) 的 `validate` 和 `test --json` 检查 `raw` 与 `errors`：

| 报错或现象 | 原因与处理 |
| --- | --- |
| 安装提示协议/宿主 API 不支持 | 检查 `apiVersion`（≤ 5）和 `minHostApiVersion`（≤ 5）是否填高或写反 |
| `returned JSON.stringify(...) instead of a JavaScript value` | 回调末尾误用了 `JSON.stringify()`，直接返回对象或数组即可 |
| `lyrics candidate[n] is missing ...` | API 4+ 歌词候选缺少 `tags.ti/ar/al/date` |
| `cover result[n] is missing ...` | API 4+ 封面候选缺少 `title/artist/album/date` 或封面 URL |
| `InternalError: interrupted` | 单次执行超过 QuickJS 超时限制（15 秒），避免在单次调用中串行请求过多接口 |
| `Platform.xxx is not a function` | 宿主或 Devkit 版本过旧，或 `minHostApiVersion` 声明过低 |
| `Only relative .js/.mjs module imports are supported` | 模块导入必须以 `./` 或 `../` 开头并写出扩展名，不支持裸包名、网络模块或 `require` |
| `Promise is still pending but no runnable jobs remain` | 返回的 Promise 在微任务队列清空后仍挂起；宿主不提供定时器或原生异步 I/O，需确保 Promise 可通过现有微任务完成 |
