@echo off
cd /d "%~dp0"
set "JAVA_HOME=D:\JDK\jdk_17"
set "PATH=%JAVA_HOME%\bin;D:\Maven\apache-maven-3.9.11\bin;%PATH%"

netstat -ano | findstr ":6379 " | findstr "LISTENING" >nul 2>&1
if errorlevel 1 (
    if exist "tools\redis\redis-server.exe" (
        echo [INFO] Starting local Redis on 127.0.0.1:6379 ...
        start "Local-Redis" /min "tools\redis\redis-server.exe" "tools\redis\redis.windows.conf"
        timeout /t 2 /nobreak >nul
    )
)

if not exist "ruoyi-admin\target\jxxdxy-igs.jar" (
    echo [INFO] Building backend JAR with Maven...
    call mvn package -DskipTests
    if errorlevel 1 (
        echo [ERROR] Maven build failed.
        pause
        exit /b 1
    )
)

echo [INFO] Starting backend at http://localhost:8887 ...
java -Dfile.encoding=UTF-8 -jar "ruoyi-admin\target\jxxdxy-igs.jar"
pause