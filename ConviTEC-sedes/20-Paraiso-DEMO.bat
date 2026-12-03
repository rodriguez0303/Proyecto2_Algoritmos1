@echo off
chcp 65001 >nul
title Paraíso - DEMO (puerto 8090)
cd /d "%~dp0.."
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "PAR" "Paraíso" "localhost" 5672 "guest" "guest" 8090 "datos" "src/main/resources/rutas.json" "Paraíso"
pause
