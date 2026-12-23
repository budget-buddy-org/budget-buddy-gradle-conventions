#!/usr/bin/env bash
set -euo pipefail

repo="$PWD/build/smoke-repo"
./gradlew build publishToMavenLocal -PreleaseVersion=1.2.3 -Dmaven.repo.local="$repo"
./gradlew -p smoke clean check --configuration-cache -Dmaven.repo.local="$repo"
grep -q '<sessioninfo .*<sessioninfo ' smoke/build/reports/jacoco/test/jacocoTestReport.xml
