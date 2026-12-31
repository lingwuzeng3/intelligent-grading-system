@echo off
rem Scanner bridge service - start (Windows)
title Scanner Bridge 9090
rem 关闭本窗口的“快速编辑”：在黑窗口里点/拖选文字会让输出阻塞、服务假死
reg add "HKCU\Console\Scanner Bridge 9090" /v QuickEdit /t REG_DWORD /d 0 /f >nul 2>&1
cd /d %~dp0
python -u scanner_bridge.py
pause
