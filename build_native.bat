@echo off
setlocal enabledelayedexpansion
REM =============================================================================
REM build_native.bat - Script build DLL C/JNI cho SmartStay Manager (Windows)
REM
REM Yeu cau:
REM   - CMake 3.20+ (trong PATH)
REM   - MinGW-w64 (GCC) hoac Visual Studio Build Tools
REM   - JAVA_HOME duoc set trong moi truong
REM =============================================================================

echo ============================================
echo  SmartStay - Build Native Library (DLL)
echo ============================================

REM --- Kiem tra CMake ---
cmake --version >nul 2>&1
if not %ERRORLEVEL% == 0 (
    echo [ERROR] CMake khong tim thay. Cai dat CMake va them vao PATH.
    exit /b 1
)

REM --- Kiem tra JAVA_HOME ---
if "%JAVA_HOME%" == "" (
    echo [ERROR] JAVA_HOME chua duoc set.
    echo         Vi du: set JAVA_HOME=C:\Program Files\Java\jdk-21
    exit /b 1
)
echo [INFO] JAVA_HOME = %JAVA_HOME%

REM --- Chon generator: uu tien MinGW neu co gcc ---
set "USE_MINGW=0"
gcc --version >nul 2>&1
if %ERRORLEVEL% == 0 (
    set "USE_MINGW=1"
)

REM --- Xoa cmake cache cu de tranh xung dot toolchain ---
if exist "build\cmake\CMakeCache.txt" (
    echo [INFO] Xoa cmake cache cu...
    del /f /q "build\cmake\CMakeCache.txt" >nul 2>&1
)
if exist "build\cmake\CMakeFiles" (
    rmdir /s /q "build\cmake\CMakeFiles" >nul 2>&1
)

REM --- Tao thu muc build ---
if not exist "build\cmake" mkdir "build\cmake"
cd build\cmake

REM --- Configure ---
if "%USE_MINGW%" == "1" (
    echo [INFO] Tim thay GCC - dung generator: MinGW Makefiles
    cmake ../.. -G "MinGW Makefiles" -DCMAKE_BUILD_TYPE=Release
) else (
    echo [INFO] Dung generator: Ninja ^(MSVC^)
    cmake ../.. -G "Ninja" -DCMAKE_BUILD_TYPE=Release
)

if not %ERRORLEVEL% == 0 (
    echo [ERROR] CMake configure that bai.
    cd ..\..
    exit /b 1
)

REM --- Build ---
echo [INFO] Building DLL...
cmake --build .
if not %ERRORLEVEL% == 0 (
    echo [ERROR] Build that bai.
    cd ..\..
    exit /b 1
)

cd ..\..

REM --- Kiem tra output ---
if exist "build\native\smartstay_manager_native.dll" (
    echo.
    echo [SUCCESS] DLL da duoc tao: build\native\smartstay_manager_native.dll
    echo.
    echo Buoc tiep theo: Chay gradlew run de khoi dong ung dung.
) else (
    echo.
    echo [WARNING] Khong tim thay DLL trong build\native\
    echo           Kiem tra log CMake o tren.
    exit /b 1
)
echo.
endlocal
