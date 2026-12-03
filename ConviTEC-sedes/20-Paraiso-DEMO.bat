@echo off
chcp 65001 >nul
title Paraíso - DEMO (puerto 8090)
cd /d "%~dp0.."
call "%~dp0config.bat"
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "PAR" "Paraíso" "%RABBIT_HOST%" %RABBIT_PUERTO% "%RABBIT_USUARIO%" "%RABBIT_CLAVE%" 8090 "%CARPETA_DATOS%" "%RUTA_GRAFO%" "Paraíso"
pause
