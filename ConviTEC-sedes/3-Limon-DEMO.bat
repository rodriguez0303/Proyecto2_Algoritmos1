@echo off
chcp 65001 >nul
title Limón - DEMO (puerto 8084)
cd /d "%~dp0.."
call "%~dp0config.bat"
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "LIM" "Limón" "%RABBIT_HOST%" %RABBIT_PUERTO% "%RABBIT_USUARIO%" "%RABBIT_CLAVE%" 8084 "%CARPETA_DATOS%" "%RUTA_GRAFO%" "Limón"
pause
