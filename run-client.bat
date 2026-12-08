@echo off
setlocal
pushd "%~dp0"
call build.bat
if errorlevel 1 (
  popd
  exit /b 1
)
java -cp "build\classes" edu.cnaat.app.ClientMain
set RUN_RESULT=%ERRORLEVEL%
popd
exit /b %RUN_RESULT%
