@echo off
chcp 65001 >nul
title Cañas - DEMO (puerto 8085)
cd /d "%~dp0.."
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "CAN" "Cañas" "localhost" 5672 "guest" "guest" 8085 "datos" "src/main/resources/rutas.json" "Cañas"
pause
