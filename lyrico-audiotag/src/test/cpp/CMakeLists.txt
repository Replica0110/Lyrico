cmake_minimum_required(VERSION 3.21)
project(audiotag_tests LANGUAGES C CXX)

# Desktop-only tests, using the same TagLib source and fixtures as the Android library.
set(native "${CMAKE_CURRENT_SOURCE_DIR}/../../main/cpp")
set(BUILD_BINDINGS OFF)
set(BUILD_TESTING OFF)
add_subdirectory("${native}/taglib" taglib EXCLUDE_FROM_ALL)
get_target_property(tag_headers tag INCLUDE_DIRECTORIES)

add_executable(audiotag_tests audio_tag_test.cpp "${native}/audio_file.cpp"
        "${native}/metadata_stream.cpp" "${native}/tag_writer.cpp")
target_compile_features(audiotag_tests PRIVATE cxx_std_17)
target_include_directories(audiotag_tests PRIVATE "${native}" "${native}/taglib/taglib" ${tag_headers})
target_link_libraries(audiotag_tests PRIVATE tag)

enable_testing()
add_test(NAME audiotag COMMAND audiotag_tests WORKING_DIRECTORY "${native}/taglib/tests/data")
