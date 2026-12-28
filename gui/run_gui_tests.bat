@echo off
cd /d "%~dp0.."
if not exist src\simulator\Parser.java (
    echo M2 Parser.java is not in src\simulator yet. Merge M2 first, then run this again.
    exit /b 1
)
if exist out_gui_test rmdir /s /q out_gui_test
mkdir out_gui_test
javac --release 17 -d out_gui_test src\simulator\*.java gui\src\simulator\GuiSession.java gui\tests\GuiSessionTest.java
if errorlevel 1 exit /b 1
java -cp out_gui_test simulator.GuiSessionTest
