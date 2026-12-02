cmake_minimum_required(VERSION 3.22.1)
project("telefam_core" LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(
    telefam_core
    SHARED
    telefam_crypto.cpp
    telefam_jni.cpp
)

find_library(log-lib log)

target_link_libraries(
    telefam_core
    ${log-lib}
)
