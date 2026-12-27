@echo off
setlocal
for /f "tokens=2 delims=:" %%A in ('chcp') do set "oldcp=%%A"
chcp 65001 >nul
cd /d "%~dp0"
if not defined JAVA_HOME if exist "%ProgramFiles%\Android\Android Studio\jbr\bin\java.exe" set "JAVA_HOME=%ProgramFiles%\Android\Android Studio\jbr"
if not defined ANDROID_HOME if exist "%LOCALAPPDATA%\Android\Sdk" set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
call gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain > check-log.txt 2>&1
if errorlevel 1 (
  type check-log.txt
  echo Жобаны жинау кезінде қате шықты. check-log.txt файлын тексеріңіз.
) else (
  echo Жоба сәтті жиналды. APK файлы — app\build\outputs\apk\debug\app-debug.apk
  start "" explorer.exe "app\build\outputs\apk\debug"
)
echo Жалғастыру үшін кез келген пернені басыңыз.
pause >nul
if defined oldcp chcp %oldcp% >nul
