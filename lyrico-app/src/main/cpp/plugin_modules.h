#pragma once

#include <filesystem>
#include <string>
#include "plugin_jobs.h"

extern "C" {
#include "quickjs.h"
}

// One module graph per plugin runtime. All methods run on its owning JS thread.
class PluginModules {
public:
    PluginModules(JSContext *context, PluginJobs &jobs) : context_(context), jobs_(jobs) {}
    ~PluginModules();
    PluginModules(const PluginModules &) = delete;
    PluginModules &operator=(const PluginModules &) = delete;

    bool load(const std::string &root, const std::string &entry);
    bool loaded() const { return !JS_IsUndefined(exports_); }
    JSValue function(const char *name) const;

private:
    JSContext *context_;
    PluginJobs &jobs_;
    std::filesystem::path root_;
    JSValue exports_ = JS_UNDEFINED;
    bool started_ = false;

    std::string resolve(const std::string &base, const std::string &specifier) const;
    JSValue compile(const std::string &name, bool main);
    static char *normalize(JSContext *ctx, const char *base, const char *name, void *opaque);
    static JSModuleDef *loader(JSContext *ctx, const char *name, void *opaque, JSValueConst attributes);
    static int checkAttributes(JSContext *ctx, void *opaque, JSValueConst attributes);
};
