@echo off
REM Compiles if needed and launches Delta Bank.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0build.ps1" run
