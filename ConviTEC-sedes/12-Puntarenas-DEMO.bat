@echo off
chcp 65001 >nul
title Puntarenas - DEMO (puerto 8086)
cd /d "%~dp0.."
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "PUN" "Puntarenas" "localhost" 5672 "guest" "guest" 8086 "datos" "src/main/resources/rutas.json" "Puntarenas"
pause
