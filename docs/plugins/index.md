# Lyrico 插件

Lyrico 的在线搜索能力由 JavaScript 插件提供，运行在 Android 端嵌入式 QuickJS 引擎中。

## 我想使用插件

- [使用插件](./using.md) — 导入本地 ZIP、添加在线订阅、启用与排序、配置参数和排错。

## 我想开发插件

建议按顺序阅读：

1. [从零编写插件](./examples.md) — 完整可运行的最小插件示例与打包流程
2. [插件包结构](./composition.md) — 目录约定、入口脚本、普通脚本拼接、ESM 加载和大小限制
3. [插件函数](./plugin-functions.md) — `searchSongs`、`getLyrics`、`searchCovers` 的入参和返回格式
4. [配置与运行时字段](./config-metadata.md) — `request.config`、`fields` 标准字段与 `internal` 私有上下文
5. [Manifest 参考](./manifest.md) — `manifest.json` 全部字段、配置控件、`dependency` 与在线更新目录
6. [宿主 API 参考](./host-api.md) — `Platform.*` 原生能力（HTTP、加密、编码、缓存、XML、日志等）

进阶与参考：

- [API 版本沿革](./api-versions.md) — `apiVersion`（1–5）与 `minHostApiVersion`（1–5）的区别、迁移指南与排障
- [插件国际化](./i18n.md) — `@` 资源引用、`locales/*.json` 与 `Platform.i18n`
- [本地调试插件](./debugging.md) — 使用 `plugin-devkit` 在电脑端校验、测试和打包
- [架构与生命周期](./overview.md) — 插件从导入校验、隔离运行到卸载的完整机制

## 最小插件长什么样？

下面的最小插件使用默认的普通脚本格式，只需要 `manifest.json` 和 `source.js`；如需 `import` / `export`，见 [ESM 模块入口](./manifest.md#esm-模块入口-host-api5)。

```text
com.example.source/
├── manifest.json
└── source.js
```

```json
// manifest.json
{
  "id": "com.example.source",
  "name": "示例插件",
  "versionCode": 1,
  "versionName": "1.0.0",
  "apiVersion": 5
}
```

```javascript
// source.js（普通脚本通过全局函数提供回调）
function searchSongs(request) {
  return [{ id: "12345", title: "示例歌曲", artist: "示例歌手" }];
}
```
