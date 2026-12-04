#include "plugin_modules.h"

#include <chrono>
#include <fstream>
#include <functional>
#include <iostream>
#include <memory>
#include <stdexcept>

namespace fs = std::filesystem;

void expect(bool condition, const std::string &message) {
    if (!condition) throw std::runtime_error(message);
}

struct Fixture {
    fs::path root = fs::temp_directory_path() /
            ("lyrico-esm-" + std::to_string(std::chrono::steady_clock::now().time_since_epoch().count()));
    JSRuntime *runtime = JS_NewRuntime();
    JSContext *context = JS_NewContext(runtime);
    bool interrupted = false;
    PluginJobs jobs{context, [this] { return interrupted; }};
    std::unique_ptr<PluginModules> modules = std::make_unique<PluginModules>(context, jobs);

    Fixture() { fs::create_directories(root); }
    ~Fixture() {
        modules.reset();
        JS_FreeContext(context);
        JS_FreeRuntime(runtime);
        fs::remove_all(root);
    }
    void write(const std::string &name, const std::string &source) {
        const auto path = root / fs::u8path(name);
        fs::create_directories(path.parent_path());
        std::ofstream(path) << source;
    }
    std::string string(JSValue value) {
        const char *text = JS_ToCString(context, value);
        const std::string result = text ? text : "";
        if (text) JS_FreeCString(context, text);
        JS_FreeValue(context, value);
        return result;
    }
    std::string error() {
        JSValue exception = JS_GetException(context);
        std::string result = string(JS_DupValue(context, exception));
        if (JS_IsObject(exception)) result += "\n" + string(JS_GetPropertyStr(context, exception, "stack"));
        JS_FreeValue(context, exception);
        return result;
    }
    void load(const std::string &entry = "source.js") {
        if (!modules->load(root.u8string(), entry)) throw std::runtime_error(error());
    }
    std::string call(const char *name) {
        JSValue function = modules->function(name);
        JSValue result = jobs.complete(JS_Call(context, function, JS_UNDEFINED, 0, nullptr));
        JS_FreeValue(context, function);
        if (JS_IsException(result)) throw std::runtime_error(error());
        return string(result);
    }
    void fails(const std::string &message) {
        expect(!modules->load(root.u8string(), "source.js"), "Expected module load to fail");
        const auto failure = error();
        expect(failure.find(message) != std::string::npos, "Expected '" + message + "', got " + failure);
    }
    void callFails(const std::string &message, const char *name = "searchSongs") {
        bool failed = false;
        try { call(name); }
        catch (const std::runtime_error &failure) {
            failed = true;
            expect(std::string(failure.what()).find(message) != std::string::npos, failure.what());
        }
        expect(failed, "Expected callback failure containing " + message);
    }
};

int main() {
    int passed = 0;
    const auto test = [&](const char *name, const std::function<void()> &body) {
        try {
            body();
            std::cout << "PASS " << name << '\n';
            ++passed;
        } catch (const std::exception &error) {
            std::cerr << "FAIL " << name << ": " << error.what() << '\n';
            std::exit(1);
        }
    };
    test("nested imports, re-exports, mjs and module scope", [] {
        Fixture f;
        f.write("lib/value.mjs", "export const value = 42;");
        f.write("lib/nested/a.js", "export { value } from '../value.mjs';");
        f.write("source.js", "import {value} from './lib/nested/a.js'; const hidden = 1; export function searchSongs(){return value;} ");
        f.load();
        expect(f.call("searchSongs") == "42", "Wrong imported value");
        JSValue global = JS_GetGlobalObject(f.context);
        expect(JS_IsUndefined(JS_GetPropertyStr(f.context, global, "hidden")), "Module local leaked");
        JS_FreeValue(f.context, global);
    });
    test("canonical module cache and repeated calls", [] {
        Fixture f;
        f.write("lib/counter.js", "globalThis.runs=(globalThis.runs||0)+1; export let n=0; export function next(){return ++n;}");
        f.write("source.js", "import {next} from './lib/counter.js'; import './lib/../lib/counter.js'; export function searchSongs(){return next()+':'+globalThis.runs;}");
        f.load();
        expect(f.call("searchSongs") == "1:1", "Module initialized more than once");
        expect(f.call("searchSongs") == "2:1", "Module state was lost");
    });
    test("circular imports and live bindings", [] {
        Fixture f;
        f.write("a.js", "import {b} from './b.js'; export const a=20; export function total(){return a+b;}");
        f.write("b.js", "import {a} from './a.js'; export const b=22; export function read(){return a;}");
        f.write("source.js", "export {total as searchSongs} from './a.js';");
        f.load();
        expect(f.call("searchSongs") == "42", "Circular imports failed");
    });
    test("entry mjs, unicode sources and import meta", [] {
        Fixture f;
        f.write("lib/中文.js", "export const value='歌词😀'; export const main=import.meta.main;");
        f.write("入口.mjs", "import {value,main} from './lib/中文.js'; export function searchSongs(){return value+':'+main+':'+import.meta.main+':'+import.meta.url;}");
        f.load("入口.mjs");
        expect(f.call("searchSongs") == "歌词😀:false:true:lyrico-plugin:/%E5%85%A5%E5%8F%A3.mjs", "Unicode or import.meta failed");
    });
    test("existing globals remain available", [] {
        Fixture f;
        const char code[] = "globalThis.Platform={cache:{get:()=> 'existing'}};";
        JSValue result = JS_Eval(f.context, code, sizeof(code)-1, "<host>", JS_EVAL_TYPE_GLOBAL);
        JS_FreeValue(f.context, result);
        f.write("source.js", "export function searchSongs(){return Platform.cache.get('x');}");
        f.load();
        expect(f.call("searchSongs") == "existing", "Host API missing");
    });
    test("missing module diagnostics identify importer", [] {
        Fixture f;
        f.write("source.js", "import './missing.js';");
        f.fails("missing.js");
    });
    test("syntax errors retain module filename and line", [] {
        Fixture f;
        f.write("broken.js", "\n\nexport const = ;");
        f.write("source.js", "import './broken.js';");
        f.fails("broken.js:3");
    });
    test("initialization errors propagate rejection reason", [] {
        Fixture f;
        f.write("source.js", "throw new Error('initialization failed');");
        f.fails("initialization failed");
    });
    test("runtime errors retain imported filename", [] {
        Fixture f;
        f.write("broken.js", "export function fail(){\nthrow new Error('failure');\n}");
        f.write("source.js", "export {fail as searchSongs} from './broken.js';");
        f.load();
        try { f.call("searchSongs"); throw std::runtime_error("Expected failure"); }
        catch (const std::runtime_error &error) { expect(std::string(error.what()).find("broken.js:2") != std::string::npos, error.what()); }
    });
    for (const auto &specifier : {"../outside.js", "/etc/passwd", "https://example.com/a.js", "std", "./data.json", "./a.js?x", ".\\a.js"}) {
        test((std::string("reject import ") + specifier).c_str(), [specifier] {
            Fixture f;
            f.write("data.json", "{}");
            f.write("source.js", std::string("import '") + (std::string(specifier) == ".\\a.js" ? ".\\\\a.js" : specifier) + "';");
            expect(!f.modules->load(f.root.u8string(), "source.js"), "Unsafe import accepted");
            f.error();
        });
    }
    test("symlink cannot escape root", [] {
        Fixture outside;
        outside.write("outside.js", "export const x=1;");
        Fixture f;
        fs::create_symlink(outside.root / "outside.js", f.root / "link.js");
        f.write("source.js", "import './link.js';");
        f.fails("escapes plugin root");
    });
    test("module size limit", [] {
        Fixture f;
        f.write("large.js", std::string(1024*1024+1, ' '));
        f.write("source.js", "import './large.js';");
        f.fails("exceeds 1 MiB");
    });
    test("top-level await completes before callbacks are exposed", [] {
        Fixture f;
        f.write("source.js", "const value=await Promise.resolve(42); export function searchSongs(){return value;}");
        f.load();
        expect(f.call("searchSongs") == "42", "Top-level await was not completed");
    });
    test("import attributes are rejected instead of ignored", [] {
        Fixture f;
        f.write("value.js", "export default 1;");
        f.write("source.js", "import value from './value.js' with {type:'json'};");
        f.fails("Import attributes are not supported");
    });
    test("interruption applies while initializing imported modules", [] {
        Fixture f;
        int polls = 0;
        JS_SetInterruptHandler(f.runtime, [](JSRuntime *, void *opaque) {
            return ++*static_cast<int *>(opaque) > 10 ? 1 : 0;
        }, &polls);
        f.write("loop.js", "while(true) {}");
        f.write("source.js", "import './loop.js';");
        f.fails("interrupted");
        expect(polls > 10, "Interrupt handler was not called");
    });
    test("exports cannot be replaced by global callbacks", [] {
        Fixture f;
        f.write("source.js", "globalThis.searchSongs=()=> 'global'; export function getLyrics(){return null;}");
        f.load();
        JSValue function = f.modules->function("searchSongs");
        expect(JS_IsUndefined(function), "A global callback leaked into module exports");
        JS_FreeValue(f.context, function);
    });
    test("a second module entry cannot replace live exports", [] {
        Fixture f;
        f.write("source.js", "export function searchSongs(){return 'first';}");
        f.write("other.js", "export function searchSongs(){return 'second';}");
        f.load();
        expect(!f.modules->load(f.root.u8string(), "other.js"), "Second entry was accepted");
        f.error();
        expect(f.call("searchSongs") == "first", "Original exports were replaced");
    });
    test("independent runtimes have independent module state", [] {
        Fixture a;
        Fixture b;
        for (auto *f : {&a, &b}) {
            f->write("source.js", "let n=0; export function searchSongs(){return ++n;}");
            f->load();
        }
        expect(a.call("searchSongs") == "1" && a.call("searchSongs") == "2" && b.call("searchSongs") == "1", "Module state crossed runtimes");
    });
    test("async callbacks resolve before serialization", [] {
        Fixture f;
        f.write("source.js", "export async function searchSongs(){const x=await Promise.resolve(40); return x+2;}");
        f.load();
        expect(f.call("searchSongs") == "42", "Promise was not unwrapped");
    });
    test("local dynamic imports are cached and support awaited dependencies", [] {
        Fixture f;
        f.write("lib/value.mjs", "globalThis.loads=(globalThis.loads||0)+1; export const value=await Promise.resolve(42);");
        f.write("source.js", "export async function searchSongs(){const a=await import('./lib/value.mjs'); const b=await import('./lib/../lib/value.mjs'); return a.value+':'+(a===b)+':'+globalThis.loads;}");
        f.load();
        expect(f.call("searchSongs") == "42:true:1", "Dynamic import or cache failed");
        expect(f.call("searchSongs") == "42:true:1", "Repeated dynamic import reinitialized module");
    });
    test("nested dynamic import resolves against the importing module", [] {
        Fixture f;
        f.write("lib/value.js", "export const value=42;");
        f.write("lib/loader.js", "export async function read(){return (await import('./value.js')).value;}");
        f.write("source.js", "import {read} from './lib/loader.js'; export const searchSongs=read;");
        f.load();
        expect(f.call("searchSongs") == "42", "Dynamic import used entry directory");
    });
    test("top-level dynamic import and static awaited dependency", [] {
        Fixture f;
        f.write("value.js", "export const value=await Promise.resolve(40);");
        f.write("loader.js", "import {value} from './value.js'; export const total=await Promise.resolve(value+2);");
        f.write("source.js", "const m=await import('./loader.js'); export function searchSongs(){return m.total;}");
        f.load();
        expect(f.call("searchSongs") == "42", "Awaited graph did not settle");
    });
    test("async rejection retains dependency stack and permits later calls", [] {
        Fixture f;
        f.write("lib/fail.js", "export async function fail(){await 0;\nthrow new Error('async failure');}");
        f.write("source.js", "export async function searchSongs(){const m=await import('./lib/fail.js'); return m.fail();} export function getLyrics(){return 42;}");
        f.load();
        f.callFails("lib/fail.js:2");
        expect(f.jobs.reusable(), "Ordinary rejection retired runtime");
        expect(f.call("getLyrics") == "42", "Rejection corrupted next callback");
    });
    test("top-level await rejection preserves original reason", [] {
        Fixture f;
        f.write("source.js", "await Promise.reject(new Error('top-level failure'));");
        f.fails("top-level failure");
    });
    test("primitive rejection values propagate", [] {
        Fixture f;
        f.write("source.js", "export async function searchSongs(){throw null;} export async function getLyrics(){throw 'reason';}");
        f.load();
        f.callFails("null");
        f.callFails("reason", "getLyrics");
    });
    for (const auto &specifier : {"./missing.js", "../outside.js", "https://example.com/a.js", "std"}) {
        test((std::string("dynamic import rejection ") + specifier).c_str(), [specifier] {
            Fixture f;
            f.write("source.js", std::string("export function searchSongs(){return import('") + specifier + "');}");
            f.load();
            f.callFails("Cannot resolve module");
        });
    }
    test("pending callback with an empty queue fails and retires runtime", [] {
        Fixture f;
        f.write("source.js", "export function searchSongs(){return new Promise(()=>{});}");
        f.load();
        f.callFails("no runnable jobs");
        expect(!f.jobs.reusable(), "Unfinished callback runtime remained reusable");
    });
    test("pending top-level await fails instead of hanging", [] {
        Fixture f;
        f.write("source.js", "await new Promise(()=>{});");
        f.fails("no runnable jobs");
    });
    test("infinite microtask chains are bounded even after callback returns", [] {
        Fixture f;
        f.write("source.js", "export function searchSongs(){function spin(){Promise.resolve().then(spin);} spin(); return 42;}");
        f.load();
        f.callFails("Microtask budget exceeded");
        expect(!f.jobs.reusable(), "Infinite microtasks did not retire runtime");
    });
    test("host cancellation is checked between jobs", [] {
        Fixture f;
        f.write("source.js", "export async function searchSongs(){await 0; return 42;}");
        f.load();
        f.interrupted = true;
        f.callFails("interrupted");
        expect(!f.jobs.reusable(), "Cancelled runtime remained reusable");
    });
    test("infinite computation inside a continuation is interrupted", [] {
        Fixture f;
        f.write("source.js", "export async function searchSongs(){await 0; while(true){}}");
        f.load();
        int polls = 0;
        JS_SetInterruptHandler(f.runtime, [](JSRuntime *, void *opaque) { return ++*static_cast<int *>(opaque) > 10 ? 1 : 0; }, &polls);
        f.callFails("interrupted");
        expect(polls > 10, "Continuation bypassed interrupt handler");
    });
    test("classic scripts share promise completion semantics", [] {
        Fixture f;
        const char code[] = "globalThis.searchSongs=async()=>{await 0;return 42;}; searchSongs();";
        JSValue result = f.jobs.complete(JS_Eval(f.context, code, sizeof(code)-1, "source.js", JS_EVAL_TYPE_GLOBAL));
        expect(!JS_IsException(result), "Classic script Promise failed");
        expect(f.string(result) == "42", "Classic script Promise was not unwrapped");
    });
    test("resolved callback arrays serialize as data rather than a Promise object", [] {
        Fixture f;
        f.write("source.js", "export async function searchSongs(){await 0; return [{id:'1',title:'Song'}];}");
        f.load();
        JSValue function = f.modules->function("searchSongs");
        JSValue result = f.jobs.complete(JS_Call(f.context, function, JS_UNDEFINED, 0, nullptr));
        expect(!JS_IsException(result), "Callback failed");
        JSValue json = JS_JSONStringify(f.context, result, JS_UNDEFINED, JS_UNDEFINED);
        JS_FreeValue(f.context, result);
        JS_FreeValue(f.context, function);
        expect(f.string(json) == "[{\"id\":\"1\",\"title\":\"Song\"}]", "Callback Promise became an empty object");
    });
    test("deadline is checked throughout microtask draining", [] {
        Fixture f;
        int checks = 0;
        PluginJobs jobs(f.context, [&checks] { return ++checks >= 5; });
        const char code[] = "(async()=>{for(let i=0;i<100;i++) await 0; return 42;})()";
        JSValue result = jobs.complete(JS_Eval(f.context, code, sizeof(code)-1, "deadline.js", JS_EVAL_TYPE_GLOBAL));
        expect(JS_IsException(result), "Deadline was ignored");
        expect(f.error().find("timed out") != std::string::npos, "Wrong deadline error");
        expect(checks == 5 && !jobs.reusable(), "Deadline did not stop pending jobs");
    });
    std::cout << passed << " native module cases passed\n";
}
