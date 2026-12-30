cmake_minimum_required(VERSION 3.22.1)

project("headunit_lite")

# Force 16 KB memory page size alignment for Android 15+ compatibility
set(CMAKE_SHARED_LINKER_FLAGS "${CMAKE_SHARED_LINKER_FLAGS} -Wl,-z,max-page-size=16384")

# Low-latency AAudio output (dynamically resolves libaaudio)
add_library(hur_aaudio SHARED aaudio_output.cpp)
target_compile_features(hur_aaudio PRIVATE cxx_std_17)
target_compile_options(hur_aaudio PRIVATE -O3 -Wall -Wextra -Werror)
target_link_libraries(hur_aaudio PRIVATE log dl)

# Libusb JNI bridge for reliable USB Android Auto + Native USB CarPlay (usbfs)
add_library(usb1.0 SHARED IMPORTED)
set_target_properties(usb1.0 PROPERTIES
    IMPORTED_LOCATION "${CMAKE_CURRENT_SOURCE_DIR}/../jniLibs/${ANDROID_ABI}/libusb1.0.so"
)

add_library(usbhelper SHARED usbhelper.c carplay_usbfs.c)
target_link_libraries(usbhelper usb1.0 log)

# Lightweight audio time-stretcher for smooth A/V sync
add_library(hur_time_stretch SHARED audio_time_stretcher.cpp audio_time_stretcher_jni.cpp)
target_compile_features(hur_time_stretch PRIVATE cxx_std_17)
target_compile_options(hur_time_stretch PRIVATE -O3 -Wall -Wextra -Werror -fno-exceptions -fno-rtti)
if(ANDROID_ABI STREQUAL "armeabi-v7a")
    target_compile_options(hur_time_stretch PRIVATE -mfpu=vfpv3-d16)
endif()
target_link_options(hur_time_stretch PRIVATE -nostdlib++)
target_link_libraries(hur_time_stretch PRIVATE m)
