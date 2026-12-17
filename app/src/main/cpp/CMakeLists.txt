cmake_minimum_required(VERSION 3.22.1)
project(koda_audio)

add_library(koda_audio SHARED native-lib.cpp)
find_library(log-lib log)
target_link_libraries(koda_audio ${log-lib})
