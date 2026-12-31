@echo off
setlocal
cd /d "%~dp0"
call "%~dp0mvnw.cmd" -f "%~dp0pom.xml" javafx:run
exit /b %ERRORLEVEL%
