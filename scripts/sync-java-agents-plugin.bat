@echo off
chcp 65001 >nul
setlocal

rem Pack plugin next to bat, then install to Cursor local plugins.
rem Re-run will uninstall old local plugin first, then reinstall.
cd /d "%~dp0"

echo [pack] Leo Java agents -^> Cursor local plugin
echo [pack] Out: .\java-agents-style
echo [pack] Install: %%USERPROFILE%%\.cursor\plugins\local\java-agents-style
echo.

powershell -NoProfile -ExecutionPolicy Bypass -File ".\sync-java-agents-plugin.ps1" %*

if errorlevel 1 (
  echo.
  echo [pack] FAILED
  pause
  exit /b 1
)

echo.
echo [pack] OK
echo Next: Cursor -^> Developer: Reload Window
echo.
pause
endlocal
