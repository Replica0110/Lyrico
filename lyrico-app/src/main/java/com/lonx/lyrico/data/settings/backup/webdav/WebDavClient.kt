package com.lonx.lyrico.data.settings.backup.webdav

import com.lonx.lyrico.data.network.NetworkLoggingInterceptor
import java.util.concurrent.TimeUnit
import okhttp3.Credentials
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

private const val BACKUP_NAME = "Lyrico.zip"
// 解压后限制为 8 MiB，下载时为 ZIP 头和压缩开销留出余量。
private const val MAX_DOWNLOAD_BYTES = 9L * 1024 * 1024

internal enum class WebDavIssue {
    Address, Path, Authentication, Directory, Permission, Network, Server, Storage,
    Missing, InvalidBackup, TooLarge, Exists,
}

internal class WebDavException(val issue: WebDavIssue) : Exception(issue.name)

// 逐段追加相对路径，保留服务器端点（如 /dav/），不允许路径切换主机或跳出该目录。
private fun WebDavAccount.directories(): List<HttpUrl> {
    val server = serverUrl.trim().toHttpUrlOrNull()
    if (server == null || !server.isHttps || server.username.isNotEmpty() || server.password.isNotEmpty() ||
        server.query != null || server.fragment != null
    ) throw WebDavException(WebDavIssue.Address)
    if ("://" in path || '\\' in path) throw WebDavException(WebDavIssue.Path)
    val base = if (server.encodedPath.endsWith('/')) server else server.newBuilder().addPathSegment("").build()
    return path.split('/').filter { it.isNotEmpty() }.runningFold(base) { parent, segment ->
        if (segment == "." || segment == "..") throw WebDavException(WebDavIssue.Path)
        parent.newBuilder().addPathSegment(segment).addPathSegment("").build()
    }
}

private fun HttpUrl.backupFile(): HttpUrl = newBuilder().addPathSegment(BACKUP_NAME).build()

internal class WebDavClient(private val client: () -> OkHttpClient) {
    private fun request(account: WebDavAccount, url: HttpUrl): Request.Builder {
        return Request.Builder().url(url)
            .header("Authorization", Credentials.basic(account.user, account.password, Charsets.UTF_8))
            .header("Cache-Control", "no-cache, no-store")
    }

    private fun execute(request: Request.Builder): Response {
        // 沿用全局代理和网络绑定。备份请求包含凭据及私有数据，禁止日志、缓存及重定向。
        val http = client().newBuilder()
            .cache(null)
            .followRedirects(false)
            .followSslRedirects(false)
            .callTimeout(30, TimeUnit.SECONDS)
            .apply { interceptors().removeAll { it is NetworkLoggingInterceptor } }
            .build()
        return http.newCall(request.build()).execute()
    }

    fun test(account: WebDavAccount) {
        checkDirectory(account, create = false)
    }

    private fun exists(account: WebDavAccount, url: HttpUrl): Boolean {
        val probe = request(account, url).header("Depth", "0").method("PROPFIND", ByteArray(0).toRequestBody())
        return execute(probe).use {
            when (it.code) {
                207 -> true
                404 -> false
                else -> it.fail()
            }
        }
    }

    // 从目标目录向上找到可访问的父目录，只有手动备份时才逐级创建缺少的目录。
    private fun checkDirectory(account: WebDavAccount, create: Boolean): HttpUrl {
        val directories = account.directories()
        val parent = directories.indexOfLast { exists(account, it) }
        if (parent < 0) throw WebDavException(WebDavIssue.Directory)
        if (!create) return directories.last()
        for (directory in directories.drop(parent + 1)) {
            execute(request(account, directory).method("MKCOL", null)).use { response ->
                if (response.code == 201) return@use
                if (response.code in listOf(405, 409) && exists(account, directory)) return@use
                response.fail()
            }
        }
        return directories.last()
    }

    fun upload(account: WebDavAccount, bytes: ByteArray, overwrite: Boolean) {
        val file = checkDirectory(account, create = true).backupFile()
        val put = request(account, file)
        if (!overwrite) {
            // 部分服务器忽略条件写入，先检查文件，再防止确认前其他设备抢先创建。
            if (exists(account, file)) throw WebDavException(WebDavIssue.Exists)
            put.header("If-None-Match", "*")
        }
        val body = bytes.toRequestBody("application/zip".toMediaType())
        execute(put.put(body)).use {
            if (it.code == 412 && !overwrite) throw WebDavException(WebDavIssue.Exists)
            if (it.code !in listOf(200, 201, 204)) it.fail()
        }
    }

    fun download(account: WebDavAccount): ByteArray {
        execute(request(account, account.directories().last().backupFile())).use { response ->
            if (response.code == 404) throw WebDavException(WebDavIssue.Missing)
            if (response.code != 200) response.fail()
            val body = response.body
            if (body.contentLength() > MAX_DOWNLOAD_BYTES || body.source().request(MAX_DOWNLOAD_BYTES + 1)) {
                throw WebDavException(WebDavIssue.TooLarge)
            }
            val bytes = body.bytes()
            if (bytes.size < 4 || bytes[0] != 'P'.code.toByte() || bytes[1] != 'K'.code.toByte()) {
                throw WebDavException(WebDavIssue.InvalidBackup)
            }
            return bytes
        }
    }

    private fun Response.fail(): Nothing = throw WebDavException(
        when (code) {
            401 -> WebDavIssue.Authentication
            403 -> WebDavIssue.Permission
            404, 405, 409, in 300..399 -> WebDavIssue.Directory
            else -> WebDavIssue.Server
        }
    )
}
