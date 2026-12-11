@echo off
REM ============================================================
REM  Copies dist\attendance-portal.war into Tomcat 9 and starts it.
REM  Usage:  deploy-to-tomcat.bat "C:\apache-tomcat-9.0.98"
REM  (or set CATALINA_HOME and run it with no argument)
REM ============================================================
setlocal
cd /d "%~dp0"

set "TOMCAT=%~1"
if "%TOMCAT%"=="" set "TOMCAT=%CATALINA_HOME%"
if "%TOMCAT%"=="" (
    echo Tell me where Tomcat is, for example:
    echo    deploy-to-tomcat.bat "C:\apache-tomcat-9.0.98"
    pause
    exit /b 1
)
if not exist "%TOMCAT%\webapps" (
    echo [ERROR] "%TOMCAT%\webapps" not found - is that the Tomcat folder?
    pause
    exit /b 1
)

if not exist dist\attendance-portal.war (
    call build.bat nopause
    if errorlevel 1 exit /b 1
)

echo Removing old copy...
if exist "%TOMCAT%\webapps\attendance-portal" rmdir /s /q "%TOMCAT%\webapps\attendance-portal"
copy /y dist\attendance-portal.war "%TOMCAT%\webapps\" >nul

echo Starting Tomcat...
set "CATALINA_HOME=%TOMCAT%"
call "%TOMCAT%\bin\startup.bat"

echo.
echo  Wait about 10 seconds, then open: http://localhost:8080/attendance-portal/
echo  Login: admin / admin123
timeout /t 10 >nul
start "" http://localhost:8080/attendance-portal/
