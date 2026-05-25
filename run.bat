@echo off
set JADE_JAR=lib\jade.jar
if not exist %JADE_JAR% ( echo jade.jar manquant & pause & exit /b 1 )

echo === Compilation ===
if not exist bin mkdir bin
javac -cp "%JADE_JAR%" -d bin src\multicriteria\*.java
if errorlevel 1 ( echo Compilation echouee & pause & exit /b 1 )
echo [OK] Compilation reussie

set MODE=%1
if "%MODE%"=="" set MODE=container

if "%MODE%"=="container" (
    java -cp "bin;%JADE_JAR%" multicriteria.InterContainerLauncher
)
if "%MODE%"=="platform1" (
    java -cp "bin;%JADE_JAR%" multicriteria.Platform1Launcher
)
if "%MODE%"=="platform2" (
    java -cp "bin;%JADE_JAR%" multicriteria.Platform2Launcher
)
pause
