@echo off
set "PROJECT_DIR=%~dp0"

start "Diario Musical - Spring Boot" /D "%PROJECT_DIR%" cmd /k "call mvnw.cmd spring-boot:run"
start "Diario Musical - Vite" /D "%PROJECT_DIR%frontend" cmd /k "call npm run dev"