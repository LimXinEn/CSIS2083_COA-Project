#!/bin/sh
cd "$(dirname "$0")/.." || exit 1
if [ ! -f src/simulator/Parser.java ]; then echo "M2 Parser.java is not in src/simulator yet. Merge M2 first."; exit 1; fi
if [ -n "$PATH_TO_FX" ]; then
    FXARGS="--module-path $PATH_TO_FX --add-modules javafx.controls"
else
    FXARGS="--add-modules javafx.controls"
fi
rm -rf out_gui
mkdir out_gui
javac $FXARGS -d out_gui src/simulator/*.java gui/src/simulator/*.java || exit 1
java $FXARGS -cp out_gui simulator.GuiLauncher
