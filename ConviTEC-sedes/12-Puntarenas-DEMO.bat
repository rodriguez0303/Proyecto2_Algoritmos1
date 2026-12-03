@echo off
chcp 65001 >nul
title Puntarenas - DEMO (puerto 8086)
cd /d "%~dp0.."
call "%~dp0config.bat"
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "PUN" "Puntarenas" "%RABBIT_HOST%" %RABBIT_PUERTO% "%RABBIT_USUARIO%" "%RABBIT_CLAVE%" 8086 "%CARPETA_DATOS%" "%RUTA_GRAFO%" "Puntarenas"
pause
