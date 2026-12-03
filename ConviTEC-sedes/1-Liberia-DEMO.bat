@echo off
chcp 65001 >nul
title Liberia - DEMO (puerto 8081)
cd /d "%~dp0.."
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "LIB" "Liberia" "localhost" 5672 "guest" "guest" 8081 "datos" "src/main/resources/rutas.json" "Liberia"
pause
