@echo off
chcp 65001 >nul
title Siquirres - DEMO (puerto 8093)
cd /d "%~dp0.."
call "%~dp0config.bat"
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "SIQ" "Siquirres" "%RABBIT_HOST%" %RABBIT_PUERTO% "%RABBIT_USUARIO%" "%RABBIT_CLAVE%" 8093 "%CARPETA_DATOS%" "%RUTA_GRAFO%" "Siquirres"
pause
