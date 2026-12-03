@echo off
chcp 65001 >nul
title Orotina - NORMAL (puerto 8087)
cd /d "%~dp0.."
java -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "ORO" "Orotina" "localhost" 5672 "guest" "guest" 8087 "datos" "src/main/resources/rutas.json" "Orotina"
pause
