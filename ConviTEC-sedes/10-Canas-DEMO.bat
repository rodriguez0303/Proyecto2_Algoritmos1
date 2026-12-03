@echo off
chcp 65001 >nul
title Cañas - DEMO (puerto 8085)
cd /d "%~dp0.."
call "%~dp0config.bat"
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "CAN" "Cañas" "%RABBIT_HOST%" %RABBIT_PUERTO% "%RABBIT_USUARIO%" "%RABBIT_CLAVE%" 8085 "%CARPETA_DATOS%" "%RUTA_GRAFO%" "Cañas"
pause
