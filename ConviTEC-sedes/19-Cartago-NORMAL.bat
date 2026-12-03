@echo off
chcp 65001 >nul
title Cartago - NORMAL (puerto 8089)
cd /d "%~dp0.."
java -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "CAR" "Cartago" "localhost" 5672 "guest" "guest" 8089 "datos" "src/main/resources/rutas.json" "Cartago"
pause
