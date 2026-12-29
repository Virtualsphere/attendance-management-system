@echo off
rem Builds dist\VirtualsphereAttendance\VirtualsphereAttendance.exe (no console window, bundled Java runtime).
rem Requires JDK 21+ (javac, jar, jpackage) on PATH.
setlocal enabledelayedexpansion
cd /d "%~dp0"

set APP_NAME=VirtualsphereAttendance
set MAIN_CLASS=com.virtualsphere.attendance.App

echo [1/5] Cleaning...
if exist build rmdir /s /q build
if exist "dist\%APP_NAME%" rmdir /s /q "dist\%APP_NAME%"
mkdir build\classes build\input

echo [2/5] Compiling...
rem Quoted, forward-slash paths so a project folder containing spaces still compiles.
(for /r src %%f in (*.java) do (set "p=%%f" & echo "!p:\=/!")) > build\sources.txt
javac --release 21 -encoding UTF-8 -cp "lib\*" -d build\classes @build\sources.txt || goto :fail
robocopy src\assets build\classes\assets /s /njh /njs /ndl /nfl /nc /ns >nul

echo [3/5] Packaging jar...
jar --create --file build\input\%APP_NAME%.jar --main-class %MAIN_CLASS% -C build\classes . || goto :fail
copy /y lib\*.jar build\input\ >nul

echo [4/5] Creating icon...
java tools\MakeIcon.java icon.png build\icon.ico || goto :fail

echo [5/5] Running jpackage...
jpackage ^
  --type app-image ^
  --name %APP_NAME% ^
  --input build\input ^
  --main-jar %APP_NAME%.jar ^
  --main-class %MAIN_CLASS% ^
  --icon build\icon.ico ^
  --vendor "Virtualsphere Technologies" ^
  --app-version 1.0.0 ^
  --java-options "--enable-native-access=ALL-UNNAMED" ^
  --dest dist || goto :fail

echo.
echo Done: dist\%APP_NAME%\%APP_NAME%.exe
exit /b 0

:fail
echo.
echo BUILD FAILED
exit /b 1
