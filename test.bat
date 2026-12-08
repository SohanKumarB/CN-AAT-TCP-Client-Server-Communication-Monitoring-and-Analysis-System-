@echo off
setlocal
setlocal EnableDelayedExpansion
pushd "%~dp0"
call build.bat
if errorlevel 1 (
  popd
  exit /b 1
)
if not exist "build\test-classes" mkdir "build\test-classes"
if exist "build\test-sources.txt" del "build\test-sources.txt"
for /r "src\test\java" %%F in (*.java) do (
  set "SOURCE=%%F"
  set "SOURCE=!SOURCE:\=\\!"
  echo "!SOURCE!">>"build\test-sources.txt"
)
javac --release 17 -encoding UTF-8 -cp "build\classes" -d "build\test-classes" @"build\test-sources.txt"
set TEST_COMPILE_RESULT=%ERRORLEVEL%
del "build\test-sources.txt"
if not "%TEST_COMPILE_RESULT%"=="0" (
  popd
  exit /b %TEST_COMPILE_RESULT%
)
java -ea -cp "build\classes;build\test-classes" edu.cnaat.ServerIntegrationTest
set TEST_RESULT=%ERRORLEVEL%
popd
exit /b %TEST_RESULT%
