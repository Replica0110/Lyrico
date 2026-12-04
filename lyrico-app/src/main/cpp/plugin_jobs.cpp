#include "plugin_jobs.h"

JSValue PluginJobs::complete(JSValue value) {
    if (JS_IsException(value)) {
        // A thrown callback can leave unfinished continuations behind.
        if (JS_IsJobPending(JS_GetRuntime(context_)) || (interrupted_ && interrupted_())) reusable_ = false;
        return value;
    }
    size_t count = 0;
    while (true) {
        if (!reusable_ || (interrupted_ && interrupted_())) {
            reusable_ = false;
            JS_FreeValue(context_, value);
            return JS_ThrowInternalError(context_, "JavaScript execution interrupted or timed out");
        }
        if (!JS_IsJobPending(JS_GetRuntime(context_))) break;
        if (count++ >= limit_) {
            reusable_ = false;
            JS_FreeValue(context_, value);
            return JS_ThrowInternalError(context_, "Microtask budget exceeded");
        }
        JSContext *jobContext = nullptr;
        if (JS_ExecutePendingJob(JS_GetRuntime(context_), &jobContext) < 0) {
            reusable_ = false;
            JS_FreeValue(context_, value);
            JSValue error = JS_GetException(jobContext ? jobContext : context_);
            return JS_Throw(context_, error);
        }
    }
    if (!JS_IsPromise(value)) return value;
    const auto status = JS_PromiseState(context_, value);
    if (status == JS_PROMISE_PENDING) {
        reusable_ = false;
        JS_FreeValue(context_, value);
        return JS_ThrowInternalError(context_, "Promise is still pending but no runnable jobs remain; external asynchronous events are not supported");
    }
    JSValue result = JS_PromiseResult(context_, value);
    JS_FreeValue(context_, value);
    return status == JS_PROMISE_REJECTED ? JS_Throw(context_, result) : result;
}
