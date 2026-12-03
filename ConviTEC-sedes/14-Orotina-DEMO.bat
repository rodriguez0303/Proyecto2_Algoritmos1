@echo off
chcp 65001 >nul
title Orotina - DEMO (puerto 8087)
cd /d "%~dp0.."
call "%~dp0config.bat"
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "ORO" "Orotina" "%RABBIT_HOST%" %RABBIT_PUERTO% "%RABBIT_USUARIO%" "%RABBIT_CLAVE%" 8087 "%CARPETA_DATOS%" "%RUTA_GRAFO%" "Orotina"
pause
