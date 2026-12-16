#!/bin/bash
# Usage: ./build.sh /path/to/folia-26.3.jar
# Use the same server jar your Storia server uses (or its API jar).
set -e
API_JAR="$1"
if [ -z "$API_JAR" ]; then echo "Usage: ./build.sh /path/to/folia-or-storia-jar"; exit 1; fi
rm -rf out && mkdir -p out
javac --release 21 -cp "$API_JAR" -d out src/main/java/lk/spearswap/SpearSwapFolia.java
cp src/main/resources/* out/
jar cf SpearSwapFolia-1.0.0.jar -C out .
echo "Built SpearSwapFolia-1.0.0.jar, put it in your server plugins folder."
