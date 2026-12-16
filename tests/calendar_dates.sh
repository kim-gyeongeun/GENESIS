#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
OUT=$(mktemp -d)
trap 'rm -rf "$OUT"' EXIT
javac -d "$OUT" app/src/main/java/com/genesis/life/CalendarDates.java tests/java-fixture/com/genesis/life/CalendarDatesTest.java
java -cp "$OUT" com.genesis.life.CalendarDatesTest
