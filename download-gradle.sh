#!/bin/bash
echo "Downloading gradle-wrapper.jar..."
cd gradle/wrapper

# 尝试多个源
urls=(
    "https://raw.githubusercontent.com/gradle/gradle/master/gradle/wrapper/gradle-wrapper.jar"
    "https://github.com/gradle/gradle/releases/download/v8.1.1/gradle-8.1.1-all.zip"
    "https://services.gradle.org/distributions/gradle-8.1.1-bin.zip"
)

for url in "${urls[@]}"; do
    echo "Trying: $url"
    curl -L -f -o gradle-wrapper.jar "$url" && break
done

if [ -f gradle-wrapper.jar ]; then
    ls -lh gradle-wrapper.jar
    echo "Download completed"
else
    echo "Download failed"
fi
