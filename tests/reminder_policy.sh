#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
OUT=$(mktemp -d)
trap 'rm -rf "$OUT"' EXIT
javac -d "$OUT" tests/java-fixture/org/json/*.java app/src/main/java/com/genesis/life/ReminderPlan.java tests/java-fixture/com/genesis/life/ReminderPlanTest.java
java -cp "$OUT" com.genesis.life.ReminderPlanTest
