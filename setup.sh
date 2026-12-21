#!/bin/bash
set -euo pipefail
mkdir -p dev
cd dev
fetch() { curl --fail --location --silent --show-error --output "$1" "$2"; }
fetch build.zip https://dl.google.com/android/repository/build-tools_r35_linux.zip
fetch platform.zip https://dl.google.com/android/repository/platform-35_r02.zip
fetch ecj.jar https://repo.maven.apache.org/maven2/org/eclipse/jdt/ecj/3.39.0/ecj-3.39.0.jar
fetch http.jar https://repo.maven.apache.org/maven2/org/nanohttpd/nanohttpd/2.3.1/nanohttpd-2.3.1.jar
fetch zxing.jar https://repo.maven.apache.org/maven2/com/google/zxing/core/3.5.3/core-3.5.3.jar
sha256sum -c ../dependencies.sha256
unzip -qo build.zip
unzip -qo platform.zip
