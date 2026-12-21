cmake_minimum_required(VERSION 3.22)
project(dapple_whisper C CXX)

# ggml is an order of magnitude slower in Debug, so every variant of this build is optimised.
set(CMAKE_BUILD_TYPE Release CACHE STRING "" FORCE)

# One build, many CPUs: ggml compiles several CPU variants and loads the fastest one the phone supports.
set(BUILD_SHARED_LIBS ON CACHE BOOL "" FORCE)
set(GGML_BACKEND_DL ON CACHE BOOL "" FORCE)
set(GGML_CPU_ALL_VARIANTS ON CACHE BOOL "" FORCE)
set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_SERVER OFF CACHE BOOL "" FORCE)

add_subdirectory(whisper.cpp)

add_library(dapple_whisper SHARED whisper_jni.cpp)
target_link_libraries(dapple_whisper whisper log)
