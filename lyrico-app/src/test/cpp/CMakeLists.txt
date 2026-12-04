cmake_minimum_required(VERSION 3.16)
project(lyrico_module_tests LANGUAGES C CXX)

set(NATIVE_DIR "${CMAKE_CURRENT_LIST_DIR}/../../main/cpp")
add_library(test_quickjs STATIC
    "${NATIVE_DIR}/quickjs-ng/quickjs.c"
    "${NATIVE_DIR}/quickjs-ng/libregexp.c"
    "${NATIVE_DIR}/quickjs-ng/libunicode.c"
    "${NATIVE_DIR}/quickjs-ng/dtoa.c")
target_include_directories(test_quickjs PUBLIC "${NATIVE_DIR}/quickjs-ng")
target_compile_features(test_quickjs PRIVATE c_std_11)

add_executable(plugin_modules_test plugin_modules_test.cpp "${NATIVE_DIR}/plugin_modules.cpp" "${NATIVE_DIR}/plugin_jobs.cpp")
target_include_directories(plugin_modules_test PRIVATE "${NATIVE_DIR}")
target_compile_features(plugin_modules_test PRIVATE cxx_std_17)
target_link_libraries(plugin_modules_test PRIVATE test_quickjs m pthread)
enable_testing()
add_test(NAME plugin_modules COMMAND plugin_modules_test)
