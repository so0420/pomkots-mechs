@echo off
rem Builds the mod jar. Usage: build.bat [gradle args]    e.g. build.bat clean build
rem Downloads JDK 25 into .jdk\ and the sound files when they are missing.
rem Keep this file ASCII with CRLF line endings: cmd misreads anything else.
setlocal EnableExtensions
cd /d "%~dp0"

set "JDK="
for /f "usebackq delims=" %%i in (`powershell -NoProfile -ExecutionPolicy Bypass -File "scripts\prepare-build.ps1"`) do set "JDK=%%i"
if not defined JDK goto :nojdk
if not exist "%JDK%\bin\javac.exe" goto :nojdk
set "JAVA_HOME=%JDK%"
echo JDK: %JAVA_HOME%

if "%~1"=="" (
  call gradlew.bat build
) else (
  call gradlew.bat %*
)
if errorlevel 1 goto :failed

echo.
echo Done. Output folder: %~dp0build\libs
dir /b "build\libs\*.jar" 2>nul | findstr /v /c:"-sources.jar"
call :pause_if_clicked
exit /b 0

:nojdk
echo Could not prepare JDK 25. Install it and set JAVA_HOME, then try again.
call :pause_if_clicked
exit /b 1

:failed
echo.
echo Build failed.
call :pause_if_clicked
exit /b 1

rem Keeps the window open when the file was double-clicked.
:pause_if_clicked
echo %cmdcmdline% | findstr /i /c:"%~nx0" >nul && pause
exit /b 0
