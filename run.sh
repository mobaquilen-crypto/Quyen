#!/bin/bash
echo "================================================"
echo "  Contest Testing System - IOI/ICPC Tool"
echo "================================================"
echo ""

# Check Java
if ! command -v java &> /dev/null; then
    echo "[ERROR] Java not found! Install JDK 17+"
    echo "  Ubuntu/Debian: sudo apt install openjdk-17-jdk"
    echo "  macOS:         brew install openjdk@17"
    exit 1
fi

JAVA_VER=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}' | cut -d'.' -f1)
if [ "$JAVA_VER" -lt 17 ] 2>/dev/null; then
    echo "[WARNING] Java $JAVA_VER detected. JDK 17+ recommended."
fi

# Build if needed
JAR="target/ContestTestingSystem-1.0.0.jar"
if [ ! -f "$JAR" ]; then
    echo "[INFO] JAR not found. Building with Maven..."
    mvn package -q
    if [ $? -ne 0 ]; then
        echo "[ERROR] Build failed. Run: mvn package"
        exit 1
    fi
fi

echo "[INFO] Starting application..."
java -Xmx512m -Xms128m \
     -Dfile.encoding=UTF-8 \
     -Dawt.useSystemAAFontSettings=on \
     -Dswing.aatext=true \
     -jar "$JAR"
