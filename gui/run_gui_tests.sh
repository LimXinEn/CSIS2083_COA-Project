#!/bin/sh
cd "$(dirname "$0")/.." || exit 1
if [ ! -f src/simulator/Parser.java ]; then echo "M2 Parser.java is not in src/simulator yet. Merge M2 first."; exit 1; fi
rm -rf out_gui_test
mkdir out_gui_test
javac --release 17 -d out_gui_test src/simulator/*.java gui/src/simulator/GuiSession.java gui/tests/GuiSessionTest.java || exit 1
java -cp out_gui_test simulator.GuiSessionTest
