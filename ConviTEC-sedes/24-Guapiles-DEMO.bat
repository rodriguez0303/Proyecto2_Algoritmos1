@echo off
chcp 65001 >nul
title Guápiles - DEMO (puerto 8092)
cd /d "%~dp0.."
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "GUA" "Guápiles" "localhost" 5672 "guest" "guest" 8092 "datos" "src/main/resources/rutas.json" "Guápiles"
pause
