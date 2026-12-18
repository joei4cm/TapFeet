cmake_minimum_required(VERSION 3.18)

project(fcitx5-android-lib-fcitx5 VERSION ${VERSION_NAME})

# For reproducible build
add_link_options("LINKER:--hash-style=gnu,--build-id=none")

# dummy target to export src/main/cpp/cmake
add_custom_target(cmake)
# dummy target to export build/devel/usr/lib/cmake
add_custom_target(devel)
# dummy target to export "notifications_public.h"
add_custom_target(notifications)

set(CMAKE_MODULE_PATH "${CMAKE_CURRENT_SOURCE_DIR}/cmake" ${CMAKE_MODULE_PATH})

# cmake/FindECM.cmake
find_package(ECM)

# prebuilt libintl-lite
set(LibIntl_DIR "${PREBUILT_DIR}/libintl-lite/${ANDROID_ABI}/lib/cmake")
find_package(LibIntl)

# prebuilt libuv
set(libuv_DIR "${PREBUILT_DIR}/libuv/${ANDROID_ABI}/lib/cmake/libuv")
find_package(libuv)
set(LIBUV_TARGET libuv::uv_a)

include("${CMAKE_CURRENT_SOURCE_DIR}/cmake/Fcitx5AndroidInstallDirs.cmake")
# LIBDATADIR is not a standard CMake install dir, defined in fcitx5/CMakeLists.txt#L169
set(CMAKE_INSTALL_LIBDATADIR "/usr/lib")

# hook add_custom_command before configuring fcitx5
include("${CMAKE_CURRENT_SOURCE_DIR}/cmake/HookAddCustomCommand.cmake")

# TapFeet overlay: rank English spell hints by .fscd frequency so short prefixes
# (e.g. "u") surface up/us/use/under instead of obscure stubs (ud/ug/uh…).
set(_tapfeet_spell_overlay "${CMAKE_CURRENT_SOURCE_DIR}/overlays/spell-custom-dict.cpp")
set(_tapfeet_spell_dest "${CMAKE_CURRENT_SOURCE_DIR}/fcitx5/src/modules/spell/spell-custom-dict.cpp")
if(EXISTS "${_tapfeet_spell_overlay}" AND EXISTS "${_tapfeet_spell_dest}")
    configure_file("${_tapfeet_spell_overlay}" "${_tapfeet_spell_dest}" COPYONLY)
endif()

option(ENABLE_TEST "" OFF)
option(ENABLE_COVERAGE "" OFF)
option(ENABLE_ENCHANT "" OFF)
option(ENABLE_X11 "" OFF)
option(ENABLE_WAYLAND "" OFF)
option(ENABLE_DBUS "" OFF)
option(ENABLE_DOC "" OFF)
option(ENABLE_SERVER "" OFF)
option(ENABLE_KEYBOARD "" OFF)
option(USE_SYSTEMD "" OFF)
option(ENABLE_XDGAUTOSTART "" OFF)
option(ENABLE_EMOJI "" OFF)
option(ENABLE_LIBUUID "" OFF)
add_subdirectory(fcitx5)
# for std::osyncstream
target_compile_options(Fcitx5Utils PRIVATE "-fexperimental-library")
