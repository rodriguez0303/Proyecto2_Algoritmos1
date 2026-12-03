@echo off
chcp 65001 >nul
setlocal EnableDelayedExpansion
title ConviTEC - Iniciar otra sede
cd /d "%~dp0.."
call "%~dp0config.bat"

echo ============================================================
echo   INICIAR OTRA SEDE DE CONVITEC
echo ============================================================
echo.
echo  Ubicaciones del grafo (vertice de origen):
echo.
echo    1. Liberia        6. San José       11. Guápiles
echo    2. Cañas          7. Heredia        12. Siquirres
echo    3. Puntarenas     8. Cartago        13. Limón
echo    4. Orotina        9. Paraíso
echo    5. Alajuela      10. Turrialba
echo.
set /p OPC="Numero de la ubicacion (1-13): "

if "%OPC%"=="1"  set "LUGAR=Liberia"
if "%OPC%"=="2"  set "LUGAR=Cañas"
if "%OPC%"=="3"  set "LUGAR=Puntarenas"
if "%OPC%"=="4"  set "LUGAR=Orotina"
if "%OPC%"=="5"  set "LUGAR=Alajuela"
if "%OPC%"=="6"  set "LUGAR=San José"
if "%OPC%"=="7"  set "LUGAR=Heredia"
if "%OPC%"=="8"  set "LUGAR=Cartago"
if "%OPC%"=="9"  set "LUGAR=Paraíso"
if "%OPC%"=="10" set "LUGAR=Turrialba"
if "%OPC%"=="11" set "LUGAR=Guápiles"
if "%OPC%"=="12" set "LUGAR=Siquirres"
if "%OPC%"=="13" set "LUGAR=Limón"

if not defined LUGAR (
  echo.
  echo Opcion no valida.
  pause
  exit /b
)

echo.
echo  Codigo de la sede: 3 letras, sin tildes ni espacios. Ejemplos: HER, CAR, PUN
echo  NO use LIB, SJO, LIM ni ALA si esas sedes estan abiertas.
set /p CODIGO="Codigo: "

echo.
echo  Puerto web: use uno libre. Ocupados por las 4 sedes: 8081, 8082, 8083, 8084
set /p PUERTO="Puerto (ejemplo 8085): "

echo.
set /p DEMO="Modo demo? (s/n): "
set "OPCION_DEMO="
if /i "%DEMO%"=="s" set "OPCION_DEMO="-Dconvitec.modoDemo=true""

title !CODIGO! - !LUGAR! (puerto !PUERTO!)
echo.
echo ============================================================
echo  Sede:   !CODIGO! - !LUGAR!
echo  Panel:  http://localhost:!PUERTO!/
if defined OPCION_DEMO (echo  Modo:   DEMO) else (echo  Modo:   NORMAL)
echo ============================================================
echo.

java !OPCION_DEMO! -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "!CODIGO!" "!LUGAR!" "%RABBIT_HOST%" %RABBIT_PUERTO% "%RABBIT_USUARIO%" "%RABBIT_CLAVE%" !PUERTO! "%CARPETA_DATOS%" "%RUTA_GRAFO%" "!LUGAR!"
pause
