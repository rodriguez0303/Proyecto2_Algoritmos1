@echo off
chcp 65001 >nul
title Alajuela - DEMO (puerto 8082)
cd /d "%~dp0.."
call "%~dp0config.bat"
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "ALA" "Alajuela" "%RABBIT_HOST%" %RABBIT_PUERTO% "%RABBIT_USUARIO%" "%RABBIT_CLAVE%" 8082 "%CARPETA_DATOS%" "%RUTA_GRAFO%" "Alajuela"
pause
