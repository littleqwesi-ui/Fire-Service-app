#!/usr/bin/env sh
# Build and run Fire Service IRS without an IDE (needs JDK 17 or newer).
cd "$(dirname "$0")" || exit 1
rm -rf bin && mkdir bin
javac -encoding UTF-8 -d bin -sourcepath src src/com/fireservice/Main.java || { echo "Build failed. Is the JDK installed? Try: javac -version"; exit 1; }
java -cp bin com.fireservice.Main
