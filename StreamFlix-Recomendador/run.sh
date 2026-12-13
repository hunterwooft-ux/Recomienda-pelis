#!/usr/bin/env bash
# Compila y ejecuta el proyecto (requiere JDK 17 o superior)
set -e
mkdir -p out
javac -encoding UTF-8 -d out src/main/java/streamflix/*.java
java -cp out streamflix.Main
