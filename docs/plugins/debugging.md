# 本地调试插件

开发插件时，无需每次修改都打包导入手机。可以使用官方仓库 [Lyrico-Plugins](https://github.com/Replica0110/Lyrico-Plugins) 提供的 `plugin-devkit` 在电脑端校验、测试和打包。

工具位于仓库的 `tools/plugin-devkit/` 目录，需要 **Node.js 20+** 和系统可用的 **`curl`** 命令。

## 运行方式

在 `Lyrico-Plugins` 根目录直接运行：

```bash
node tools/plugin-devkit/src/cli.js validate ./my-plugin
node tools/plugin-devkit/src/cli.js inspect ./my-plugin
node tools/plugin-devkit/src/cli.js test ./my-plugin searchSongs --keyword "晴天"
node tools/plugin-devkit/src/cli.js pack ./my-plugin
```

或者进入 `tools/plugin-devkit` 执行 `npm link` 后直接使用 `lyrico-plugin` 命令。

ESM 插件需要支持 Host API 5 的 Devkit；执行 `test` 时启用 Node VM 模块：

```bash
node --experimental-vm-modules tools/plugin-devkit/src/cli.js test ./my-plugin searchSongs --keyword "晴天"
```

## 常用命令

### 1. 校验结构与契约（`validate`）

```bash
lyrico-plugin validate ./my-plugin
```

检查 `manifest.json` 格式、ID 与版本号、路径安全、`capabilities`、`configFields`、`i18n` 资源完整性以及插件大小限制。

### 2. 查看插件摘要（`inspect`）

```bash
lyrico-plugin inspect ./my-plugin
# 检查指定语言下的国际化解析结果
lyrico-plugin inspect ./my-plugin --locales zh-CN,en --json
```

输出插件元数据、能力声明、配置项，以及普通脚本的拼接顺序或 ESM 入口文件；ESM 依赖在执行时按导入关系加载。

### 3. 测试插件函数（`test`）

```bash
# 搜索歌曲
lyrico-plugin test ./my-plugin searchSongs --keyword "晴天" --page-size 5

# 搜索封面
lyrico-plugin test ./my-plugin searchCovers --keyword "晴天"

# 获取歌词（传入 song JSON 文件）
lyrico-plugin test ./my-plugin getLyrics --song ./song.json --logs
```

加 `--json` 可输出完整的 `request`、原始返回值 `raw`、宿主解析结果 `parsed`、`warnings` 和 `errors`。

**模拟用户配置**：如果插件依赖 `configFields` 参数，可通过 `--config ./config.json` 传入：

```json
{
  "api_key": "xxx",
  "region": "cn"
}
```

### 4. 打包为 ZIP（`pack`）

```bash
lyrico-plugin pack ./my-plugin
# 默认输出到 dist/<plugin-id>-<versionName>.zip，可用 --out 指定路径
```

## 注意事项

`plugin-devkit` 在桌面端 Node.js 中模拟宿主环境，网络栈、TLS 指纹、系统 User-Agent 及部分 JS 引擎细节与 Android 端 QuickJS 仍有差异。发布前请务必在手机端 Lyrico 中实际导入并测试完整流程。
