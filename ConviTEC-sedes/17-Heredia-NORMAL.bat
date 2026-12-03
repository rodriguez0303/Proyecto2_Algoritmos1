@echo off
chcp 65001 >nul
title Heredia - NORMAL (puerto 8088)
cd /d "%~dp0.."
call "%~dp0config.bat"
java -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "HER" "Heredia" "%RABBIT_HOST%" %RABBIT_PUERTO% "%RABBIT_USUARIO%" "%RABBIT_CLAVE%" 8088 "%CARPETA_DATOS%" "%RUTA_GRAFO%" "Heredia"
pause
