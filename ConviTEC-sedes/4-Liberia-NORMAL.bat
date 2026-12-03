@echo off
chcp 65001 >nul
title Liberia - NORMAL (puerto 8081)
cd /d "%~dp0.."
java -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "LIB" "Liberia" "localhost" 5672 "guest" "guest" 8081 "datos" "src/main/resources/rutas.json" "Liberia"
pause
