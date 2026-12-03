@echo off
chcp 65001 >nul
title Heredia - DEMO (puerto 8088)
cd /d "%~dp0.."
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "HER" "Heredia" "localhost" 5672 "guest" "guest" 8088 "datos" "src/main/resources/rutas.json" "Heredia"
pause
