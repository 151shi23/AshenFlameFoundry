cmake_minimum_required(VERSION 3.22.1)
project(mineways_core C CXX)

set(CMAKE_CXX_STANDARD 14)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# 桌面源码把 and/or/not 等当作普通标识符（MSVC 下非关键字）；clang 需关闭替代运算符关键字
set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -fno-operator-names")

# 屏蔽大量历史告警，聚焦功能性编译通过
set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -w")
set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -w")

# Android 15+ 16KB page-size 设备要求 native 库按 16KB 对齐（LOAD 段 p_align=0x4000）。
# Google 的要求覆盖 arm64-v8a 与 x86_64；armeabi-v7a 仍按 4KB 常规对齐（32 位设备无 16KB 页要求）。
if(ANDROID_ABI STREQUAL "arm64-v8a" OR ANDROID_ABI STREQUAL "x86_64")
    set(CMAKE_SHARED_LINKER_FLAGS "${CMAKE_SHARED_LINKER_FLAGS} -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384")
endif()

add_library(mineways_core SHARED
    mineways_jni.cpp
    jni_export.cpp
    export_diag.cpp
    android_port.cpp
    core/region.cpp
    core/nbt.cpp
    core/blockInfo.cpp
    core/biomes.cpp
    core/cache.cpp
    core/lodepng.cpp
    core/rwpng.cpp
    core/terrainExtData.cpp
    core/culling.cpp
    core/ObjFileManip.cpp
    core/mw_loadblock.cpp
    core/export_setup.cpp
)

target_include_directories(mineways_core PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}
    ${CMAKE_CURRENT_SOURCE_DIR}/core
)

# NDK 自带 zlib
find_library(ZLIB_LIB z)
target_link_libraries(mineways_core PRIVATE ${ZLIB_LIB} log)

# ---------------------------------------------------------------------------
# 离线种子地图内核：cubiomes（MIT License, © 2020 Cubitect）
#   源码并入 app/src/main/cpp/cubiomes/（原始文件未改），JNI 封装见 seedmap_jni.c
#   用途：种子 → 群系地图 / 结构定位 / 要塞 / 出生点 / 史莱姆区块，全部离线计算
# ---------------------------------------------------------------------------
add_library(seedmap SHARED
    seedmap_jni.c
    cubiomes/biomes.c
    cubiomes/biomenoise.c
    cubiomes/finders.c
    cubiomes/generator.c
    cubiomes/layers.c
    cubiomes/noise.c
    cubiomes/quadbase.c
    cubiomes/util.c
)

target_include_directories(seedmap PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/cubiomes)
target_link_libraries(seedmap PRIVATE log m)

# ---------------------------------------------------------------------------
# 材质包转换内核 packcore（新工具「基岩材质包转 Java」用）
#   源码 = pack_converter_COMPLETE.zip 的 java_core/packcore.c + name_data.h（138KB 映射表编译期内置，
#   无外部资源文件）；JNI 导出名已改成 Java_com_mineways_pack_PackCore_* 以对齐 com.mineways.pack.PackCore
#   C 只做像素/字符串算子（四级解析链、flipbook 拆帧、lang→JSON、pack.mcmeta），
#   PNG 编解码不在这里 —— 由 Java 侧 ImageAdapter 用 android.graphics.Bitmap 负责
# ---------------------------------------------------------------------------
add_library(packcore SHARED
    packcore/packcore.c
)

target_include_directories(packcore PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/packcore)
target_link_libraries(packcore PRIVATE log)


if(ANDROID_ABI STREQUAL "arm64-v8a" OR ANDROID_ABI STREQUAL "x86_64")
    target_link_options(packcore PRIVATE
        "-Wl,-z,max-page-size=16384" "-Wl,-z,common-page-size=16384")
endif()

# ---------------------------------------------------------------------------
# 卤蛋臻享母带-V 自研 DSP 内核 masterdsp（本地播放器音质档）
#   dsp_core 纯可移植 C++：Kaiser-sinc 重采样 + 7 段母带 EQ + M/S 声场 + 前视限幅 + TPDF
#   同一份 dsp_core.cpp 还编出 mdsp_selftest 可执行（离线自检，adb 上机跑，不进 APK）
# ---------------------------------------------------------------------------
add_library(masterdsp SHARED
    mastertape/dsp_core.cpp
    mastertape/masterdsp_jni.cpp
)

target_include_directories(masterdsp PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/mastertape)
target_compile_features(masterdsp PRIVATE cxx_std_17)
target_link_libraries(masterdsp PRIVATE log m)

if(ANDROID_ABI STREQUAL "arm64-v8a" OR ANDROID_ABI STREQUAL "x86_64")
    target_link_options(masterdsp PRIVATE
        "-Wl,-z,max-page-size=16384" "-Wl,-z,common-page-size=16384")
endif()

# 离线自检工具（可执行，AGP 不打包进 APK；产物在 .cxx 里，adb push 上机跑）
add_executable(mdsp_selftest
    mastertape/dsp_core.cpp
    mastertape/tools/selftest_main.cpp
)

target_include_directories(mdsp_selftest PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/mastertape)
target_compile_features(mdsp_selftest PRIVATE cxx_std_17)


# ---------------------------------------------------------------------------
# 格式转换内核 fmtconv（新工具「格式转换」用）
#   模型：Assimp（BSD-3-Clause）—— FetchContent 拉取；只编需要的导入/导出器控体积
#   .blend：zstd（BSD-3-Clause）解压 + NDK 自带 zlib（兼容老版 gzip 压缩）
#   图片：stb_image / stb_image_write（公有领域，已并入 third_party/stb）
# ---------------------------------------------------------------------------
include(FetchContent)

# 离线构建：允许用本机已缓存的源码目录替代 FetchContent 的 git 克隆（GitHub 连不上时用）
if(DEFINED ENV{FETCHCONTENT_SOURCE_DIR_ASSIMP} AND NOT "$ENV{FETCHCONTENT_SOURCE_DIR_ASSIMP}" STREQUAL "")
    set(FETCHCONTENT_SOURCE_DIR_ASSIMP "$ENV{FETCHCONTENT_SOURCE_DIR_ASSIMP}" CACHE PATH "" FORCE)
endif()
if(DEFINED ENV{FETCHCONTENT_SOURCE_DIR_ZSTD} AND NOT "$ENV{FETCHCONTENT_SOURCE_DIR_ZSTD}" STREQUAL "")
    set(FETCHCONTENT_SOURCE_DIR_ZSTD "$ENV{FETCHCONTENT_SOURCE_DIR_ZSTD}" CACHE PATH "" FORCE)
endif()

# Assimp 用【静态库】链进 fmtconv.so：这样只出一个 .so、打包时能被 strip、体积可控
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)

# 导入/导出器裁剪：只留常用互换格式。
# ⚠ MD2 与 MD3 必须成对保留 —— Assimp 6.0.5 的 MD3Loader 会调用 MD2::LookupNormalIndex，
#   只留 MD3 会链接期 undefined symbol（踩过）。
set(ASSIMP_BUILD_ALL_IMPORTERS_BY_DEFAULT OFF CACHE BOOL "" FORCE)
set(ASSIMP_BUILD_ALL_EXPORTERS_BY_DEFAULT OFF CACHE BOOL "" FORCE)
foreach(_imp BLEND OBJ GLTF GLTF2 FBX STL PLY DAE 3DS MD2 MD3)
    set(ASSIMP_BUILD_${_imp}_IMPORTER ON CACHE BOOL "" FORCE)
endforeach()
foreach(_exp OBJ GLTF GLTF2 STL PLY DAE 3DS FBX ASSBIN ASSXML)
    set(ASSIMP_BUILD_${_exp}_EXPORTER ON CACHE BOOL "" FORCE)
endforeach()

set(ASSIMP_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(ASSIMP_BUILD_ASSIMP_TOOLS OFF CACHE BOOL "" FORCE)
set(ASSIMP_BUILD_SAMPLES OFF CACHE BOOL "" FORCE)
set(ASSIMP_INSTALL OFF CACHE BOOL "" FORCE)
set(ASSIMP_WARNINGS_AS_ERRORS OFF CACHE BOOL "" FORCE)
set(ASSIMP_BUILD_ZLIB ON CACHE BOOL "" FORCE)
FetchContent_Declare(assimp
    GIT_REPOSITORY https://github.com/assimp/assimp.git
    GIT_TAG v6.0.5
    GIT_SHALLOW TRUE)

set(ZSTD_BUILD_PROGRAMS OFF CACHE BOOL "" FORCE)
set(ZSTD_BUILD_SHARED OFF CACHE BOOL "" FORCE)
set(ZSTD_BUILD_STATIC ON CACHE BOOL "" FORCE)
set(ZSTD_BUILD_TESTS OFF CACHE BOOL "" FORCE)
FetchContent_Declare(zstd
    GIT_REPOSITORY https://github.com/facebook/zstd.git
    GIT_TAG v1.5.7
    GIT_SHALLOW TRUE
    SOURCE_SUBDIR build/cmake)

FetchContent_MakeAvailable(assimp zstd)

add_library(fmtconv SHARED
    fmtconv/fmt_jni.cpp
    fmtconv/fmt_core.cpp)
# Java uses System.loadLibrary("fmtconv") in every build type.
set_target_properties(fmtconv PROPERTIES DEBUG_POSTFIX "")

target_include_directories(fmtconv PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}
    ${CMAKE_CURRENT_SOURCE_DIR}/third_party/stb)

target_compile_features(fmtconv PRIVATE cxx_std_17)

# 16KB 对齐（Android 15+ 要求，与 mineways_core 保持一致）
if(ANDROID_ABI STREQUAL "arm64-v8a" OR ANDROID_ABI STREQUAL "x86_64")
    target_link_options(fmtconv PRIVATE
        "-Wl,-z,max-page-size=16384" "-Wl,-z,common-page-size=16384")
endif()

target_link_libraries(fmtconv PRIVATE assimp::assimp libzstd_static z log m)
