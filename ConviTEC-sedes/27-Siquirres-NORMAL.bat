@echo off
chcp 65001 >nul
title Siquirres - NORMAL (puerto 8093)
cd /d "%~dp0.."
java -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "SIQ" "Siquirres" "localhost" 5672 "guest" "guest" 8093 "datos" "src/main/resources/rutas.json" "Siquirres"
pause
