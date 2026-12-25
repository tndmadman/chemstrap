@echo off
setlocal
cd /d "%~dp0"
where javac >nul 2>nul || goto missing
where java >nul 2>nul || goto missing
if not exist "build\classes" mkdir "build\classes"
echo Compiling ChemStrap...
(for %%F in (src\main\java\com\tndmadman\chemstrap\*.java) do echo "src/main/java/com/tndmadman/chemstrap/%%~nxF") > "build\sources.txt"
javac --release 17 -encoding UTF-8 -d "build\classes" @"build\sources.txt"
if errorlevel 1 goto failed
copy /Y "src\main\resources\research.txt" "build\classes\research.txt" >nul
if errorlevel 1 goto failed
if /I "%~1"=="--check" (
    java -Djava.awt.headless=true -cp "build\classes" com.tndmadman.chemstrap.Check
) else (
    java -cp "build\classes" com.tndmadman.chemstrap.App
)
if errorlevel 1 goto failed
exit /b 0
:missing
echo Install a Java 17 or newer JDK with java and javac on PATH.
:failed
if not defined CI pause
exit /b 1
