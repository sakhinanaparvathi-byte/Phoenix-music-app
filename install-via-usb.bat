@echo off
setlocal enabledelayedexpansion

set "APP_ID=com.phoenix.musicplayer"
set "LAUNCH_ACTIVITY=com.phoenix.musicplayer/com.example.MainActivity"
set "ROOT_DIR=%~dp0"

echo === PHOENIX USB Installer ===

set "APK_PATH="
if exist "%ROOT_DIR%.build-outputs\app-debug.apk" (
    set "APK_PATH=%ROOT_DIR%.build-outputs\app-debug.apk"
) else if exist "%ROOT_DIR%app\build\outputs\apk\debug\app-debug.apk" (
    set "APK_PATH=%ROOT_DIR%app\build\outputs\apk\debug\app-debug.apk"
) else (
    echo No pre-built APK found. Building debug APK with Gradle...
    if exist "%ROOT_DIR%gradlew.bat" (
        pushd "%ROOT_DIR%"
        call gradlew.bat :app:assembleDebug
        if errorlevel 1 (
            popd
            echo ERROR: Gradle build failed.
            pause
            exit /b 1
        )
        popd
        set "APK_PATH=%ROOT_DIR%app\build\outputs\apk\debug\app-debug.apk"
    ) else (
        echo ERROR: gradlew.bat not found. Open this project in Android Studio and run Build - Build APK(s).
        pause
        exit /b 1
    )
)

if not exist "%APK_PATH%" (
    echo ERROR: Expected APK not found at: %APK_PATH%
    pause
    exit /b 1
)
echo Using APK: %APK_PATH%

where adb >nul 2>&1
if errorlevel 1 (
    echo.
    echo ERROR: 'adb' ^(Android Platform Tools^) is not installed or not in PATH.
    echo Either:
    echo   1^) Copy "%APK_PATH%" to your phone's Download folder via USB ^(File Transfer mode^) and tap it to install.
    echo   2^) Install Android Platform Tools ^(https://developer.android.com/tools/releases/platform-tools^) and re-run this script.
    pause
    exit /b 1
)

set "DEVICE_FOUND="
for /f "skip=1 tokens=1,2" %%a in ('adb devices') do (
    if "%%b"=="device" set "DEVICE_FOUND=%%a"
)
if not defined DEVICE_FOUND (
    echo.
    echo ERROR: No authorized Android device detected over USB.
    echo On your Android 12 phone:
    echo   1^) Settings - About phone - tap "Build number" 7 times
    echo   2^) Settings - System - Developer options - enable "USB debugging"
    echo   3^) Connect with a USB data cable and tap "Allow" on the prompt.
    pause
    exit /b 1
)

echo Installing PHOENIX onto %DEVICE_FOUND%...
adb -s "%DEVICE_FOUND%" install -r "%APK_PATH%"
if errorlevel 1 (
    echo ERROR: Install failed. If an older copy signed with a different key is installed, uninstall it first.
    pause
    exit /b 1
)

echo Launching PHOENIX...
adb -s "%DEVICE_FOUND%" shell am start -n "%LAUNCH_ACTIVITY%" >nul 2>&1

echo.
echo Done! PHOENIX ^(%APP_ID%^) is installed on your phone.
pause
