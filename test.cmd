@echo off
REM Compiles and runs the test suite.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0build.ps1" test
