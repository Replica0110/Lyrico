#include "plugin_modules.h"

#include <algorithm>
#include <cctype>
#include <fstream>
#include <stdexcept>

namespace {
constexpr size_t MAX_MODULE_BYTES = 1024 * 1024;

bool inside(const std::filesystem::path &path, const std::filesystem::path &root) {
    auto current = path.begin();
    for (const auto &part : root) {
        if (current == path.end() || *current++ != part) return false;
    }
    return current != path.end();
}

std::string moduleUrl(const std::string &name) {
    constexpr char HEX[] = "0123456789ABCDEF";
    std::string url = "lyrico-plugin:/";
    for (unsigned char c : name) {
        if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') ||
            (c >= '0' && c <= '9') || c == '/' || c == '.' || c == '-' || c == '_' || c == '~') {
            url += static_cast<char>(c);
        } else {
            url += '%';
            url += HEX[c >> 4];
            url += HEX[c & 15];
        }
    }
    return url;
}
}

PluginModules::~PluginModules() {
    JS_FreeValue(context_, exports_);
}

std::string PluginModules::resolve(const std::string &base, const std::string &specifier) const {
    if ((specifier.rfind("./", 0) != 0 && specifier.rfind("../", 0) != 0) ||
        specifier.find_first_of("\\:?#") != std::string::npos ||
        specifier.find('\0') != std::string::npos) {
        throw std::runtime_error("Only relative .js/.mjs module imports are supported: " + specifier);
    }
    const auto path = std::filesystem::canonical(
            root_ / std::filesystem::u8path(base).parent_path() / std::filesystem::u8path(specifier));
    if (!inside(path, root_)) throw std::runtime_error("Module path escapes plugin root: " + specifier);
    if (!std::filesystem::is_regular_file(path)) throw std::runtime_error("Module is not a file: " + specifier);
    auto extension = path.extension().string();
    std::transform(extension.begin(), extension.end(), extension.begin(),
                   [](unsigned char c) { return static_cast<char>(std::tolower(c)); });
    if (extension != ".js" && extension != ".mjs") {
        throw std::runtime_error("Module must be a .js or .mjs file: " + specifier);
    }
    // Canonical names make aliases share QuickJS's module cache, including symlinks.
    return path.lexically_relative(root_).generic_u8string();
}

char *PluginModules::normalize(JSContext *ctx, const char *base, const char *name, void *opaque) {
    auto *modules = static_cast<PluginModules *>(opaque);
    try {
        return js_strdup(ctx, modules->resolve(base, name).c_str());
    } catch (const std::exception &error) {
        JS_ThrowReferenceError(ctx, "Cannot resolve module '%s' from '%s': %s", name, base, error.what());
        return nullptr;
    }
}

JSValue PluginModules::compile(const std::string &name, bool main) {
    try {
        // Revalidate at read time as well as normalization time.
        const auto canonicalName = resolve("", "./" + name);
        const auto path = root_ / std::filesystem::u8path(canonicalName);
        if (std::filesystem::file_size(path) > MAX_MODULE_BYTES) {
            return JS_ThrowRangeError(context_, "Module exceeds 1 MiB: %s", name.c_str());
        }
        std::ifstream input(path, std::ios::binary);
        if (!input) return JS_ThrowReferenceError(context_, "Cannot read module: %s", name.c_str());
        std::string source;
        char buffer[8192];
        while (input.read(buffer, sizeof(buffer)) || input.gcount() > 0) {
            source.append(buffer, static_cast<size_t>(input.gcount()));
            if (source.size() > MAX_MODULE_BYTES) {
                return JS_ThrowRangeError(context_, "Module exceeds 1 MiB: %s", name.c_str());
            }
        }
        if (input.bad()) return JS_ThrowReferenceError(context_, "Cannot read module: %s", name.c_str());
        JSValue compiled = JS_Eval(context_, source.c_str(), source.size(), name.c_str(),
                                   JS_EVAL_TYPE_MODULE | JS_EVAL_FLAG_COMPILE_ONLY);
        if (JS_IsException(compiled)) return compiled;
        auto *module = static_cast<JSModuleDef *>(JS_VALUE_GET_PTR(compiled));
        JSValue meta = JS_GetImportMeta(context_, module);
        if (JS_IsException(meta)) {
            JS_FreeValue(context_, compiled);
            return JS_EXCEPTION;
        }
        const auto url = moduleUrl(name);
        const int urlResult = JS_SetPropertyStr(context_, meta, "url", JS_NewString(context_, url.c_str()));
        const int mainResult = JS_SetPropertyStr(context_, meta, "main", JS_NewBool(context_, main));
        JS_FreeValue(context_, meta);
        if (urlResult < 0 || mainResult < 0) {
            JS_FreeValue(context_, compiled);
            return JS_EXCEPTION;
        }
        return compiled;
    } catch (const std::exception &error) {
        return JS_ThrowReferenceError(context_, "Cannot load module '%s': %s", name.c_str(), error.what());
    }
}

int PluginModules::checkAttributes(JSContext *ctx, void *, JSValueConst attributes) {
    if (JS_IsUndefined(attributes)) return 0;
    JSPropertyEnum *properties = nullptr;
    uint32_t count = 0;
    if (JS_GetOwnPropertyNames(ctx, &properties, &count, attributes, JS_GPN_STRING_MASK) < 0) return -1;
    JS_FreePropertyEnum(ctx, properties, count);
    if (count == 0) return 0;
    JS_ThrowTypeError(ctx, "Import attributes are not supported; only JavaScript modules can be imported");
    return -1;
}

JSModuleDef *PluginModules::loader(JSContext *, const char *name, void *opaque, JSValueConst) {
    auto *modules = static_cast<PluginModules *>(opaque);
    JSValue compiled = modules->compile(name, false);
    if (JS_IsException(compiled)) return nullptr;
    auto *module = static_cast<JSModuleDef *>(JS_VALUE_GET_PTR(compiled));
    // Compiled modules are also referenced by the context's module graph.
    JS_FreeValue(modules->context_, compiled);
    return module;
}

bool PluginModules::load(const std::string &root, const std::string &entry) {
    if (started_) {
        JS_ThrowInternalError(context_, "A runtime can load only one module entry");
        return false;
    }
    started_ = true;
    try {
        root_ = std::filesystem::canonical(std::filesystem::u8path(root));
        if (!std::filesystem::is_directory(root_)) throw std::runtime_error("Plugin root is not a directory");
        if (entry.empty() || entry.front() == '/' || entry.find_first_of("\\:") != std::string::npos) {
            throw std::runtime_error("Entry must be a relative module path");
        }
        const auto name = resolve("", "./" + entry);
        JS_SetModuleLoaderFunc2(JS_GetRuntime(context_), normalize, loader, checkAttributes, this);
        JSValue compiled = compile(name, true);
        if (JS_IsException(compiled)) return false;
        auto *module = static_cast<JSModuleDef *>(JS_VALUE_GET_PTR(compiled));
        JSValue result = jobs_.complete(JS_EvalFunction(context_, compiled));
        if (JS_IsException(result)) return false;
        JS_FreeValue(context_, result);
        exports_ = JS_GetModuleNamespace(context_, module);
        if (JS_IsException(exports_)) {
            exports_ = JS_UNDEFINED;
            return false;
        }
        return true;
    } catch (const std::exception &error) {
        JS_ThrowReferenceError(context_, "Cannot load module entry '%s': %s", entry.c_str(), error.what());
        return false;
    }
}

JSValue PluginModules::function(const char *name) const {
    return JS_GetPropertyStr(context_, exports_, name);
}
