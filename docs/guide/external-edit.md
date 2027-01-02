# 外部编辑接入

第三方音乐播放器可通过 Intent 调起 Lyrico 的单曲编辑页，直接修改歌曲标签、歌词和封面。

## 1. 准备音频 URI

获取目标音频的 `content://` URI（MediaStore、SAF 或 FileProvider），确保它支持以 `rw` 模式打开可定位的文件描述符。若使用自有 Provider，需支持 URI 读写授权。

## 2. 调起编辑页

从 Activity 发起调用：

```kotlin
val intent = Intent("com.lonx.lyrico.action.EDIT_TAG").apply {
    setPackage("com.lonx.lyrico") // 测试 Debug 版请改为 "com.lonx.lyrico.debug"
    setDataAndType(audioUri, "audio/*")
    clipData = ClipData.newRawUri("audio", audioUri)
    addFlags(
        Intent.FLAG_GRANT_READ_URI_PERMISSION or
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    )
}
startActivity(intent)
```

建议捕获 `ActivityNotFoundException`，在未安装 Lyrico 时提示用户安装。

## 3. 接收保存结果并刷新

用户点击右上角 **✓** 保存后，Lyrico 会写入文件并退出编辑页。播放器返回前台时应重新读取该歌曲的标签、歌词和封面并刷新缓存。

若需明确判断是否保存成功，可用 `ActivityResultContracts.StartActivityForResult` 替代 `startActivity()`：

```kotlin
private val editLauncher = registerForActivityResult(
    ActivityResultContracts.StartActivityForResult()
) { result ->
    if (result.resultCode == Activity.RESULT_OK) {
        result.data?.data?.let { uri ->
            // 重新读取 uri 对应歌曲并刷新缓存
        }
    }
}
```

- 保存成功：返回 `RESULT_OK`，`Intent.data` 为原始音频 URI。
- 未保存退出：返回 `RESULT_CANCELED`。有未保存的修改时，用户选择 **放弃修改** 才会退出，选择 **继续编辑** 会留在编辑页。
- 保存失败：留在编辑页提示错误，允许用户重试。

接入并验证通过后，欢迎提交 PR 将播放器加入 [已适配列表](https://github.com/Replica0110/Lyrico#已适配-lyrico-外部编辑功能的播放器)（注明播放器名称、项目链接和最低适配版本）。
