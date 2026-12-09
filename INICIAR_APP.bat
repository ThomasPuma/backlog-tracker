@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo ======================================================
echo   Iniciando Backlog Tracker (Spring Boot + Angular)...
echo ======================================================
echo.
echo 1. Levantando Backend Spring Boot en http://localhost:8080 ...
start "Backlog Tracker - Backend (8080)" /D "%~dp0backend" cmd /k ".\mvnw.cmd spring-boot:run"

echo 2. Levantando Frontend Angular en http://localhost:4200 ...
start "Backlog Tracker - Frontend (4200)" /D "%~dp0frontend" cmd /k "npx ng serve --port 4200"

echo.
echo Esperando unos segundos y abriendo el navegador...
timeout /t 8 /nobreak >nul
start "" "http://localhost:4200"
