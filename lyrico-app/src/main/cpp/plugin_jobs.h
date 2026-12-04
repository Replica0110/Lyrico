#pragma once

#include <cstddef>
#include <functional>
#include <utility>

extern "C" {
#include "quickjs.h"
}

// Drives only QuickJS jobs; external I/O remains synchronous in this runtime.
class PluginJobs {
public:
    explicit PluginJobs(JSContext *context, std::function<bool()> interrupted = {}, size_t limit = 100000)
            : context_(context), interrupted_(std::move(interrupted)), limit_(limit) {}

    // Consumes value and returns its settled result or JS_EXCEPTION.
    JSValue complete(JSValue value);
    bool reusable() const { return reusable_; }

private:
    JSContext *context_;
    std::function<bool()> interrupted_;
    size_t limit_;
    bool reusable_ = true;
};
