@echo off
REM ============================================================
REM  Builds dist\attendance-portal.war without Maven.
REM  Needs only a JDK (Java 11 or newer) - all jars are in lib\
REM ============================================================
setlocal
cd /d "%~dp0"

where javac >nul 2>nul
if errorlevel 1 (
    echo [ERROR] javac not found. Install a JDK ^(Java 11+^) and add its bin folder to PATH.
    goto :fail
)

echo Cleaning...
if exist build rmdir /s /q build
mkdir build\war\WEB-INF\classes
mkdir build\war\WEB-INF\lib
if not exist dist mkdir dist

echo Compiling Java sources...
javac --release 11 -encoding UTF-8 -nowarn ^
    -cp "lib/*;lib/provided/*" ^
    -sourcepath src\main\java ^
    -d build\war\WEB-INF\classes ^
    src\main\java\com\attendance\web\*.java ^
    src\main\java\com\attendance\sms\*.java
if errorlevel 1 goto :fail

echo Copying web files, config and libraries...
xcopy /e /i /q /y src\main\resources build\war\WEB-INF\classes >nul
xcopy /e /i /q /y src\main\webapp build\war >nul
copy /y lib\*.jar build\war\WEB-INF\lib >nul

echo Packaging WAR...
if exist dist\attendance-portal.war del /q dist\attendance-portal.war
REM A WAR is a zip file. Use the JDK "jar" tool if it is on PATH, otherwise Windows' built-in tar.
where jar >nul 2>nul
if errorlevel 1 (
    if exist "%JAVA_HOME%\bin\jar.exe" (
        "%JAVA_HOME%\bin\jar.exe" --create --file dist\attendance-portal.war -C build\war .
    ) else (
        tar --format=zip -cf dist\attendance-portal.war -C build\war index.html css js WEB-INF
    )
) else (
    jar --create --file dist\attendance-portal.war -C build\war .
)
if errorlevel 1 goto :fail

echo.
echo  OK: dist\attendance-portal.war is ready.
echo  Copy it into your Tomcat 9 "webapps" folder, start Tomcat, then open
echo  http://localhost:8080/attendance-portal/
echo.
if "%1"=="" pause
exit /b 0

:fail
echo.
echo  BUILD FAILED - see the messages above.
if "%1"=="" pause
exit /b 1
