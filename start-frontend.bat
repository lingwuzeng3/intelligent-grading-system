@echo off
cd /d "%~dp0ruoyi-ui"
set "NODE_OPTIONS=--openssl-legacy-provider"
set "port=8080"

if not exist "node_modules" (
    echo [INFO] Installing frontend dependencies...
    call npm install --legacy-peer-deps --registry=https://registry.npmmirror.com
    if errorlevel 1 (
        echo [ERROR] npm install failed.
        pause
        exit /b 1
    )
)

echo [INFO] Starting frontend at http://localhost:8080 ...
call npm run dev
pause