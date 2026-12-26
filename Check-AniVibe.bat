@echo off
setlocal
cd /d "%~dp0"
if not defined JAVA_HOME if exist "%ProgramFiles%\Android\Android Studio\jbr\bin\java.exe" set "JAVA_HOME=%ProgramFiles%\Android\Android Studio\jbr"
if not defined ANDROID_HOME if exist "%LOCALAPPDATA%\Android\Sdk" set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
call gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain > check-log.txt 2>&1
if errorlevel 1 (
  type check-log.txt
  echo FAILED. Send check-log.txt to the team.
) else (
  echo OK. APK: app\build\outputs\apk\debug\app-debug.apk
  start "" explorer.exe "app\build\outputs\apk\debug"
)
pause
