@echo off
setlocal
set GRADLE_VERSION=8.9
set GRADLE_HOME_DIR=%USERPROFILE%\.gradle\hesaby-gradle\gradle-%GRADLE_VERSION%
if exist "%GRADLE_HOME_DIR%\bin\gradle.bat" goto run
if not exist "%USERPROFILE%\.gradle\hesaby-gradle" mkdir "%USERPROFILE%\.gradle\hesaby-gradle"
set ZIP_PATH=%USERPROFILE%\.gradle\hesaby-gradle\gradle-%GRADLE_VERSION%-bin.zip
powershell -NoProfile -ExecutionPolicy Bypass -Command "Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip' -OutFile '%ZIP_PATH%'"
powershell -NoProfile -ExecutionPolicy Bypass -Command "Expand-Archive -Path '%ZIP_PATH%' -DestinationPath '%USERPROFILE%\.gradle\hesaby-gradle' -Force"
del "%ZIP_PATH%"
:run
call "%GRADLE_HOME_DIR%\bin\gradle.bat" %*
endlocal
