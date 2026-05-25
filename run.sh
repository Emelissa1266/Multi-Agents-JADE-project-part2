#!/bin/bash
# CAS 1 : ./run.sh container
# CAS 2 : ./run.sh platform1   (puis dans un 2ème terminal : ./run.sh platform2)

JADE_JAR="lib/jade.jar"
if [ ! -f "$JADE_JAR" ]; then echo "jade.jar manquant dans lib/"; exit 1; fi

mkdir -p bin
javac -cp "$JADE_JAR" -d bin src/multicriteria/*.java || exit 1
echo "[OK] Compilation réussie"

MODE=${1:-container}

case $MODE in
  container)
    java -cp "bin:$JADE_JAR" multicriteria.InterContainerLauncher ;;
  platform1)
    java -cp "bin:$JADE_JAR" multicriteria.Platform1Launcher ;;
  platform2)
    java -cp "bin:$JADE_JAR" multicriteria.Platform2Launcher ;;
esac
