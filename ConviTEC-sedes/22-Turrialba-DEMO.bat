@echo off
chcp 65001 >nul
title Turrialba - DEMO (puerto 8091)
cd /d "%~dp0.."
call "%~dp0config.bat"
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "TUR" "Turrialba" "%RABBIT_HOST%" %RABBIT_PUERTO% "%RABBIT_USUARIO%" "%RABBIT_CLAVE%" 8091 "%CARPETA_DATOS%" "%RUTA_GRAFO%" "Turrialba"
pause
