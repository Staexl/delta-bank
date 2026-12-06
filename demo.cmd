@echo off
REM Launches Delta Bank against data-demo\, seeded with a sample branch of twelve
REM customers and about four months of activity. Your real data\ folder is untouched.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0build.ps1" demo
