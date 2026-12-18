cmake_minimum_required(VERSION 3.22.1)
project(koda_audio)

find_package(oboe REQUIRED CONFIG)

add_library(koda_audio SHARED
    native-lib.cpp
    engine/synth_engine.cpp
    engine/oboe_sink.cpp)

target_include_directories(koda_audio PRIVATE engine)

find_library(log-lib log)
target_link_libraries(koda_audio oboe::oboe ${log-lib})
