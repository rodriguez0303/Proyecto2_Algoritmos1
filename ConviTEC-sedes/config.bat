@echo off
rem ============================================================
rem  CONFIGURACION COMUN DE LAS SEDES (la usan todos los .bat)
rem ============================================================
rem  Valores por defecto: RabbitMQ en esta misma maquina (Docker)
rem  y la carpeta "datos" del proyecto.
rem
rem  Para la configuracion distribuida (Tailscale, usuario propio
rem  y carpeta datos-distribuido) NO edite este archivo: copie
rem  config-local.EJEMPLO.bat como config-local.bat y cambie ahi
rem  los valores. config-local.bat no se sube a git.
rem
rem  Tambien se pueden definir antes como variables de entorno.
rem ============================================================

if not defined RABBIT_HOST    set "RABBIT_HOST=localhost"
if not defined RABBIT_PUERTO  set "RABBIT_PUERTO=5672"
if not defined RABBIT_USUARIO set "RABBIT_USUARIO=guest"
if not defined RABBIT_CLAVE   set "RABBIT_CLAVE=guest"
if not defined CARPETA_DATOS  set "CARPETA_DATOS=datos"
if not defined RUTA_GRAFO     set "RUTA_GRAFO=src/main/resources/rutas.json"

if exist "%~dp0config-local.bat" call "%~dp0config-local.bat"

echo  RabbitMQ: %RABBIT_HOST%:%RABBIT_PUERTO%  usuario: %RABBIT_USUARIO%
echo  Datos:    %CARPETA_DATOS%
if exist "%~dp0config-local.bat" (echo  Config:   config-local.bat) else (echo  Config:   valores por defecto ^(local^))
echo.
