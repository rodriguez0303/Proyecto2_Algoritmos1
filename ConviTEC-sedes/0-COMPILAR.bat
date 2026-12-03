@echo off
chcp 65001 >nul
title ConviTEC - Compilar
cd /d "%~dp0.."
echo Compilando ConviTEC en la carpeta out...
if exist out rmdir /s /q out
mkdir out
dir /s /b src\main\java\*.java > "%TEMP%\convitec-fuentes.txt"
javac -encoding UTF-8 -cp "lib/*" -d out @"%TEMP%\convitec-fuentes.txt"
if errorlevel 1 (
  echo.
  echo ERROR: no se pudo compilar. Revise los mensajes de arriba.
  del "%TEMP%\convitec-fuentes.txt"
  pause
  exit /b 1
)
del "%TEMP%\convitec-fuentes.txt"
xcopy /e /i /y /q src\main\resources out >nul
echo.
echo Compilacion correcta. Ya puede iniciar las sedes.
pause
