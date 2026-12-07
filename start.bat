@echo off
rem Lance toute l'application dans l'ordre : config, Eureka, services metier, gateway.
rem Usage : start.bat            (compile seulement si un jar manque)
rem         start.bat rebuild    (force la recompilation, a faire apres une modification du code)
setlocal EnableDelayedExpansion
cd /d "%~dp0"
title E-commerce - demarrage

set MODULES=config-server discovery-server customer-service inventory-service order-service api-gateway

where java >nul 2>nul
if errorlevel 1 goto nojava
where curl >nul 2>nul
if errorlevel 1 goto nocurl

set NEED_BUILD=0
if /i "%~1"=="rebuild" set NEED_BUILD=1
for %%M in (%MODULES%) do if not exist "%%M\target\%%M-1.0.0.jar" set NEED_BUILD=1
if "%NEED_BUILD%"=="0" goto run

where mvn >nul 2>nul
if errorlevel 1 goto nomvn
echo Compilation du projet, cela peut prendre une minute...
call mvn -q clean package -DskipTests
if errorlevel 1 goto buildfailed

:run
if not exist logs mkdir logs
echo.
echo Demarrage des services, les journaux sont dans le dossier logs
call :launch config-server 8888
call :wait config-server 8888
if errorlevel 1 goto failed
call :launch discovery-server 8761
call :wait discovery-server 8761
if errorlevel 1 goto failed
call :launch customer-service 8081
call :launch inventory-service 8083
call :launch order-service 8082
call :wait customer-service 8081
if errorlevel 1 goto failed
call :wait inventory-service 8083
if errorlevel 1 goto failed
call :wait order-service 8082
if errorlevel 1 goto failed
call :launch api-gateway 8080
call :wait api-gateway 8080
if errorlevel 1 goto failed

echo.
echo Attente de l'enregistrement des services dans Eureka...
set /a tries=0
:routes
curl -s -f -o nul --max-time 3 http://127.0.0.1:8080/customers
if not errorlevel 1 goto routes2
set /a tries+=1
if !tries! geq 60 goto routeswarn
ping -n 3 127.0.0.1 >nul
goto routes
:routes2
curl -s -f -o nul --max-time 3 http://127.0.0.1:8080/inventory/articles
if errorlevel 1 goto routesretry
curl -s -f -o nul --max-time 3 http://127.0.0.1:8080/orders
if errorlevel 1 goto routesretry
goto ready
:routesretry
set /a tries+=1
if !tries! geq 60 goto routeswarn
ping -n 3 127.0.0.1 >nul
goto routes2

:routeswarn
echo [ATTENTION] Les routes de la gateway ne repondent pas encore. Reessayez dans quelques secondes.
:ready
echo.
echo Pret : http://localhost:8080
echo Pour arreter proprement : stop.bat
if not defined NOBROWSER start "" http://localhost:8080
exit /b 0

rem ---------------------------------------------------------------
:launch
rem %1 = module, %2 = port
curl -s -o nul --max-time 2 http://127.0.0.1:%2/actuator/health
if not errorlevel 1 (
  echo   %1 tourne deja sur le port %2
  exit /b 0
)
start "%1" /min cmd /c "java -jar %1\target\%1-1.0.0.jar > logs\%1.log 2>&1"
exit /b 0

:wait
rem %1 = module, %2 = port. Attend jusqu'a 3 minutes que le service reponde.
set /a n=0
:waitloop
curl -s -o nul --max-time 2 http://127.0.0.1:%2/actuator/health
if not errorlevel 1 (
  echo   [OK] %1 sur le port %2
  exit /b 0
)
set /a n+=1
if !n! geq 90 (
  echo   [ERREUR] %1 ne repond pas. Voir logs\%1.log
  exit /b 1
)
ping -n 3 127.0.0.1 >nul
goto waitloop

rem ---------------------------------------------------------------
:nojava
echo [ERREUR] Java est introuvable dans le PATH. Installez un JDK 21 ou plus recent.
goto end
:nocurl
echo [ERREUR] curl est introuvable. Il est fourni avec Windows 10 et 11.
goto end
:nomvn
echo [ERREUR] Maven est introuvable dans le PATH. Compilez depuis Eclipse puis relancez start.bat.
goto end
:buildfailed
echo [ERREUR] La compilation a echoue. Si l'application tourne, lancez d'abord stop.bat.
goto end
:failed
echo.
echo Le demarrage a echoue. Lancez stop.bat pour arreter ce qui a demarre.
:end
if not defined NOPAUSE pause
exit /b 1
