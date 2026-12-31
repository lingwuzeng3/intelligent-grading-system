@echo off
setlocal
set "EXE=%~dp0scanner-bridge.exe"

if not exist "%EXE%" (
    echo 未找到 scanner-bridge.exe，请确认它和本文件在同一个文件夹。
    pause
    exit /b 1
)

reg add "HKCU\Software\Microsoft\Windows\CurrentVersion\Run" /v "ScannerBridge" /t REG_SZ /d "\"%EXE%\"" /f >nul
if errorlevel 1 (
    echo 设置失败，请右键以管理员身份运行本文件。
    pause
    exit /b 1
)

echo.
echo 已设置开机自启：%EXE%
echo 下次登录 Windows 会自动启动扫描桥接。
echo.
pause
