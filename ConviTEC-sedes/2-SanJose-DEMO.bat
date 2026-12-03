@echo off
chcp 65001 >nul
title San José - DEMO (puerto 8083)
cd /d "%~dp0.."
call "%~dp0config.bat"
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "SJO" "San José" "%RABBIT_HOST%" %RABBIT_PUERTO% "%RABBIT_USUARIO%" "%RABBIT_CLAVE%" 8083 "%CARPETA_DATOS%" "%RUTA_GRAFO%" "San José"
pause
