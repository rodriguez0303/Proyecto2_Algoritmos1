@echo off
chcp 65001 >nul
title Guápiles - DEMO (puerto 8092)
cd /d "%~dp0.."
call "%~dp0config.bat"
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "GUA" "Guápiles" "%RABBIT_HOST%" %RABBIT_PUERTO% "%RABBIT_USUARIO%" "%RABBIT_CLAVE%" 8092 "%CARPETA_DATOS%" "%RUTA_GRAFO%" "Guápiles"
pause
