@echo off
chcp 65001 >nul
title Turrialba - DEMO (puerto 8091)
cd /d "%~dp0.."
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "TUR" "Turrialba" "localhost" 5672 "guest" "guest" 8091 "datos" "src/main/resources/rutas.json" "Turrialba"
pause
