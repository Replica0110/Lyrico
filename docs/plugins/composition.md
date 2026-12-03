# 插件包结构

本页说明插件在文件系统中的目录组织、`entry` 入口文件、`includeDirs` 拼接机制及大小限制。

## 标准目录结构

```text
<plugin-root>/
├── manifest.json       # [必填] 插件声明
├── source.js           # [必填] 入口脚本（可通过 manifest.entry 修改）
├── lib/                # [可选] 辅助脚本目录（需在 manifest.includeDirs 中声明）
│   ├── 01_http.js
│   └── 02_parser.js
├── locales/            # [可选] 国际化资源目录（需在 manifest.i18n 中声明）
│   ├── en.json
│   └── zh-Hans.json
└── icon.png            # [可选] 插件图标（需在 manifest.icon 中声明）
```

## 入口脚本（`entry`）

在 `manifest.json` 中通过 `entry` 指定入口脚本，默认为 `"source.js"`：

- 必须为 `.js` 扩展名，且为插件根目录内的相对路径（不能包含 `..`、`\`、`\0` 或以 `/` 开头）。
- 文件大小不能超过 **1 MB**。
- QuickJS 运行环境**不支持 ES Module**（不能用 `import` / `export`），入口脚本必须定义全局函数：

```javascript
// ✅ 正确：全局函数
function searchSongs(request) {
  return [];
}

// ❌ 错误：不支持 export
export function searchSongs(request) { ... }
```

## 辅助脚本（`includeDirs` 与 `include()`）

如果逻辑较多，可以把辅助代码拆分到 `lib/` 等目录，并在 `manifest.json` 中声明：

```json
{
  "includeDirs": ["lib"]
}
```

- `includeDirs` 中的路径必须是插件根目录下的相对子目录（不能为 `"."` 或指向外部）。
- **加载与拼接规则**：运行时会按 `includeDirs` 顺序，将各目录内的 `.js` 文件按相对路径排序后拼接在入口脚本之前，并附带 `//# sourceURL=...` 方便调试。
- 辅助脚本中可调用 `include("lib/01_http.js")` 声明依赖。由于所有脚本在启动时已经预拼接，该函数本质上是路径校验——引用未在 `includeDirs` 中声明的文件会抛出错误。

## 图标（`icon`）

通过 `"icon": "icon.png"` 指定相对路径，支持 `png`、`jpg`、`jpeg`、`webp` 格式。

## 多插件 ZIP 包

一个 ZIP 压缩包可以包含多个插件目录，导入时宿主会扫描所有合法的 `manifest.json`：

```text
plugins.zip
├── com.plugin1.source/
│   ├── manifest.json
│   └── source.js
└── com.plugin2.source/
    ├── manifest.json
    └── source.js
```

::: warning 注意
- 不属于任何插件根目录的共享文件夹（如包根目录下的 `shared/`）不会被安装。
- 禁止在一个插件目录内嵌套另一个插件（安装时会自动排除嵌套子目录）。
- 在线订阅分发的包必须只包含**单个**插件。
:::

## 限制速查

| 限制项 | 上限值 |
| --- | --- |
| `manifest.json` | 128 KB |
| 入口脚本 | 1 MB |
| 单个插件总大小 | 5 MB |
| ZIP 解压后总大小 | 30 MB |
| 单包文件数 / 插件数 / 路径深度 | 1000 个 / 20 个 / 16 层 |
