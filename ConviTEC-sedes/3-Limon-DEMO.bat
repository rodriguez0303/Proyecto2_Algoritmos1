@echo off
chcp 65001 >nul
title Limón - DEMO (puerto 8084)
cd /d "%~dp0.."
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "LIM" "Limón" "localhost" 5672 "guest" "guest" 8084 "datos" "src/main/resources/rutas.json" "Limón"
pause
