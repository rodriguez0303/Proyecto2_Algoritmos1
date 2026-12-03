@echo off
chcp 65001 >nul
title Cartago - NORMAL (puerto 8089)
cd /d "%~dp0.."
call "%~dp0config.bat"
java -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "CAR" "Cartago" "%RABBIT_HOST%" %RABBIT_PUERTO% "%RABBIT_USUARIO%" "%RABBIT_CLAVE%" 8089 "%CARPETA_DATOS%" "%RUTA_GRAFO%" "Cartago"
pause
