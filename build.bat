@echo off
setlocal
setlocal EnableDelayedExpansion
pushd "%~dp0"
if not exist "build\classes" mkdir "build\classes"
if exist "build\sources.txt" del "build\sources.txt"
for /r "src\main\java" %%F in (*.java) do (
  set "SOURCE=%%F"
  set "SOURCE=!SOURCE:\=\\!"
  echo "!SOURCE!">>"build\sources.txt"
)
javac --release 17 -encoding UTF-8 -d "build\classes" @"build\sources.txt"
set BUILD_RESULT=%ERRORLEVEL%
del "build\sources.txt"
if not "%BUILD_RESULT%"=="0" (
  popd
  exit /b %BUILD_RESULT%
)
echo Build successful. Classes are in build\classes.
popd
