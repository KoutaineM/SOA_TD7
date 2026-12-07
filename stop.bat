@echo off
rem Arret propre : POST /actuator/shutdown sur chaque service, dans l'ordre inverse du demarrage.
rem Chaque service termine ses requetes en cours et se desenregistre d'Eureka.
setlocal EnableDelayedExpansion
cd /d "%~dp0"
title E-commerce - arret

echo Arret des services...
call :stop api-gateway 8080
call :stop order-service 8082
call :stop inventory-service 8083
call :stop customer-service 8081
call :stop discovery-server 8761
call :stop config-server 8888
echo Termine.
exit /b 0

:stop
rem %1 = module, %2 = port
curl -s -o nul --max-time 5 -X POST http://127.0.0.1:%2/actuator/shutdown
if errorlevel 1 (
  echo   %1 est deja arrete
  exit /b 0
)
set /a n=0
:stoploop
curl -s -o nul --max-time 2 http://127.0.0.1:%2/actuator/health
if errorlevel 1 (
  echo   [OK] %1 arrete
  exit /b 0
)
set /a n+=1
if !n! geq 30 (
  echo   [ATTENTION] %1 repond encore sur le port %2
  exit /b 1
)
ping -n 2 127.0.0.1 >nul
goto stoploop
