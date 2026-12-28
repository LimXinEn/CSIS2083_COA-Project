@echo off
cd /d "%~dp0.."
if not exist src\simulator\Parser.java (
    echo M2 Parser.java is not in src\simulator yet. Merge M2 first, then run this again.
    pause
    exit /b 1
)
if "%PATH_TO_FX%"=="" (
    for /d %%D in ("C:\javafx-sdk-*" "%USERPROFILE%\Downloads\javafx-sdk-*" "%USERPROFILE%\Desktop\javafx-sdk-*" "%USERPROFILE%\javafx-sdk-*") do if exist "%%D\lib\javafx.controls.jar" set PATH_TO_FX=%%D\lib
)
if "%PATH_TO_FX%"=="" (
    set FXARGS=--add-modules javafx.controls
    echo No javafx-sdk folder found. Trying the JavaFX that comes with your JDK.
) else (
    set FXARGS=--module-path "%PATH_TO_FX%" --add-modules javafx.controls
    echo Using JavaFX from %PATH_TO_FX%
)
if exist out_gui rmdir /s /q out_gui
mkdir out_gui
javac %FXARGS% -d out_gui src\simulator\*.java gui\src\simulator\*.java
if errorlevel 1 (
    echo.
    echo Compile failed. If the errors mention javafx, your JDK has no JavaFX. Set PATH_TO_FX to the lib folder of the JavaFX SDK.
    pause
    exit /b 1
)
java %FXARGS% -cp out_gui simulator.GuiLauncher
if errorlevel 1 pause
