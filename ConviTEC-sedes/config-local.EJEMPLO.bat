@echo off
rem ============================================================
rem  CONFIGURACION LOCAL (ejemplo)
rem ============================================================
rem  1. Copie este archivo como config-local.bat (misma carpeta).
rem  2. Cambie los valores de abajo.
rem  config-local.bat esta en .gitignore: sus credenciales no
rem  se suben al repositorio.
rem
rem  Todas las maquinas deben apuntar al MISMO RabbitMQ y usar
rem  el mismo usuario. Cada maquina abre solo sus propias sedes.
rem  No use los caracteres ! ni %% en la contrasena.
rem ============================================================

rem IP de Tailscale de la maquina que tiene RabbitMQ (ejemplo 100.x.y.z)
set "RABBIT_HOST=100.0.0.0"
set "RABBIT_PUERTO=5672"

rem Usuario dedicado de RabbitMQ (guest solo funciona desde localhost)
set "RABBIT_USUARIO=convitec"
set "RABBIT_CLAVE=cambie-esta-clave"

rem Carpeta de datos de la configuracion distribuida
set "CARPETA_DATOS=datos-distribuido"
