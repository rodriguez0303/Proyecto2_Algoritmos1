@echo off
chcp 65001 >nul
title Alajuela - DEMO (puerto 8082)
cd /d "%~dp0.."
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "ALA" "Alajuela" "localhost" 5672 "guest" "guest" 8082 "datos" "src/main/resources/rutas.json" "Alajuela"
pause
