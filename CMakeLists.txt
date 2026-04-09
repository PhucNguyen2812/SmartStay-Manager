cmake_minimum_required(VERSION 3.20)
project(SmartStayNative C)

set(CMAKE_C_STANDARD 11)
set(CMAKE_C_STANDARD_REQUIRED ON)

# --- Tìm JDK để lấy JNI headers ---
# Ưu tiên JAVA_HOME được set trong môi trường
if(DEFINED ENV{JAVA_HOME})
    set(JAVA_HOME_DIR $ENV{JAVA_HOME})
else()
    # Fallback: tìm java.exe
    find_program(JAVA_EXEC java)
    if(JAVA_EXEC)
        get_filename_component(JAVA_BIN_DIR ${JAVA_EXEC} DIRECTORY)
        set(JAVA_HOME_DIR "${JAVA_BIN_DIR}/..")
    endif()
endif()

if(NOT JAVA_HOME_DIR)
    message(FATAL_ERROR "JAVA_HOME không được thiết lập. Vui lòng set biến môi trường JAVA_HOME.")
endif()

message(STATUS "JAVA_HOME: ${JAVA_HOME_DIR}")

# --- Include JNI Headers ---
set(JNI_INCLUDE_DIRS
    "${JAVA_HOME_DIR}/include"
    "${JAVA_HOME_DIR}/include/win32"  # Windows-specific
)

# --- Source files ---
set(SOURCE_FILES
    src/main/c/tinh_toan_phong.c
)

# --- Build DLL ---
add_library(smartstay_manager_native SHARED ${SOURCE_FILES})

target_include_directories(smartstay_manager_native PRIVATE
    ${JNI_INCLUDE_DIRS}
    src/main/c/include
)

# --- Output directory ---
set_target_properties(smartstay_manager_native PROPERTIES
    RUNTIME_OUTPUT_DIRECTORY "${CMAKE_SOURCE_DIR}/build/native"
    RUNTIME_OUTPUT_DIRECTORY_DEBUG "${CMAKE_SOURCE_DIR}/build/native"
    RUNTIME_OUTPUT_DIRECTORY_RELEASE "${CMAKE_SOURCE_DIR}/build/native"
    PREFIX ""   # Không thêm "lib" prefix trên Windows
)

# --- Compiler flags ---
if(MSVC)
    target_compile_options(smartstay_manager_native PRIVATE /W4 /WX)
else()
    # MinGW / GCC
    target_compile_options(smartstay_manager_native PRIVATE -Wall -Wextra -Werror)
endif()

message(STATUS "DLL sẽ được output vào: ${CMAKE_SOURCE_DIR}/build/native")
