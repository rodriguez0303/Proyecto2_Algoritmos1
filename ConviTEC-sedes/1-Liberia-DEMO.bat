@echo off
chcp 65001 >nul
title Liberia - DEMO (puerto 8081)
cd /d "%~dp0.."
call "%~dp0config.bat"
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "LIB" "Liberia" "%RABBIT_HOST%" %RABBIT_PUERTO% "%RABBIT_USUARIO%" "%RABBIT_CLAVE%" 8081 "%CARPETA_DATOS%" "%RUTA_GRAFO%" "Liberia"
pause
