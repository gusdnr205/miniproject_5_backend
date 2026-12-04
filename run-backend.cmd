@echo off
setlocal
cd /d "%~dp0"
set "JAVA_HOME=C:\Program Files\Java\jdk-17"
if not exist "%JAVA_HOME%\bin\javac.exe" (
  echo JDK 17 not found. Update JAVA_HOME in this file.
  pause
  exit /b 1
)
call gradlew.bat bootRun
pause
