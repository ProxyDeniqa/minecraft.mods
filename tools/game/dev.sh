#!/bin/bash
# compile the test helpers (DevKit is merged into the mechforge mod only at run time)
cd ~/g; CP="cls:neoforge-21.1.249.jar:$(ls -d libs/*.jar | tr '\n' ':')"
javac -nowarn -proc:none -d dev/cls -cp "$CP" dev/src/com/proxydeniqa/mechforge/*.java 2>&1 | grep -A3 error
javac -nowarn -proc:none -d probe/cls -cp "dev/cls:$CP" probe/src/probe/*.java 2>&1 | grep -A3 error
