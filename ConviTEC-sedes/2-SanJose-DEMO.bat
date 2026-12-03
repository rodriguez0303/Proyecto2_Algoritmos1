@echo off
chcp 65001 >nul
title San José - DEMO (puerto 8083)
cd /d "%~dp0.."
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "SJO" "San José" "localhost" 5672 "guest" "guest" 8083 "datos" "src/main/resources/rutas.json" "San José"
pause
