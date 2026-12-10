@echo off
setlocal EnableExtensions DisableDelayedExpansion
cd /d "%~dp0" || exit /b 1
if not exist "pom.xml" goto missing
if not exist "mvnw.cmd" goto missing
if not exist ".mvn\wrapper\maven-wrapper.properties" goto missing
set "JAVA_CMD=java"
if defined JAVA_HOME set "JAVA_CMD=%JAVA_HOME%\bin\java.exe"
set "JAVA_CHECK=%TEMP%\careerpath-java-%RANDOM%-%RANDOM%.txt"
"%JAVA_CMD%" -version >"%JAVA_CHECK%" 2>&1
if errorlevel 1 (
  del "%JAVA_CHECK%" 2>nul
  goto javaerror
)
for /f "usebackq tokens=3" %%V in (`findstr /i "version" "%JAVA_CHECK%"`) do set "JAVA_VERSION=%%~V"
del "%JAVA_CHECK%" 2>nul
for /f "tokens=1 delims=." %%M in ("%JAVA_VERSION%") do set "JAVA_MAJOR=%%M"
if not "%JAVA_MAJOR%"=="21" goto javaerror
if not defined DB_USER set "DB_USER=sa"
if not defined DB_PASSWORD (
    echo Enter SQL Server password for your local database.
    set /p "DB_PASSWORD=DB_PASSWORD (visible input): "
)
if not defined DB_PASSWORD (
    echo ERROR: SQL Server password is required. Set DB_PASSWORD then retry.
    goto failed
)
echo Starting CareerPath Booking. Check database setup in HUONG_DAN.md.
echo URL: http://localhost:8081/  - or the configured PORT.
call "%~dp0mvnw.cmd" clean spring-boot:run
if errorlevel 1 goto failed
exit /b 0
:missing
echo ERROR: Project files are missing. Extract the complete ZIP first.
goto failed
:javaerror
echo ERROR: Install JDK 21 and set JAVA_HOME or PATH correctly.
:failed
echo See README.md. Check the error above, Maven internet access and SQL Server configuration.
pause
exit /b 1
