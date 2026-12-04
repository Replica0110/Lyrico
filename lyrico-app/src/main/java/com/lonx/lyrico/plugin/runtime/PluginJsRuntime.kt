package com.lonx.lyrico.plugin.runtime

interface PluginJsRuntime : AutoCloseable {
    val isReusable: Boolean get() = true
    fun resetCancellation() {}
    fun cancelInvocation() {}
    fun eval(script: String, filename: String = "<eval>"): String
    fun loadModule(pluginRoot: String, entry: String) {
        error("This runtime does not support ES modules")
    }
    fun call(functionName: String, requestJson: String): String
}
