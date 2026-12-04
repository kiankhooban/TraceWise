#!/usr/bin/env sh
# Builds what the KUMA Docker image needs, from the repository root's sources:
#   my-agent.jar   the evaluation JAR (java -jar my-agent.jar --eval-session)
#   eval-seed.db   the database every Case starts from (sample data, rules, recorded triage; no key needed)
#   data/replays   the recordings, for the key-free local check
# then builds the image java-agent-eval:tracewise.
set -e
kuma=$(cd "$(dirname "$0")" && pwd)
repo=$(dirname "$kuma")
(cd "$repo" && ./mvnw -q -pl eval -am package -DskipTests)
cp "$repo/eval/target/tracewise-eval.jar" "$kuma/my-agent.jar"
rm -f "$kuma/eval-seed.db"
(cd "$repo" && java -jar "$kuma/my-agent.jar" --build-seed "$kuma/eval-seed.db")
rm -rf "$kuma/data" && mkdir -p "$kuma/data" && cp -R "$repo/data/replays" "$kuma/data/replays"
mkdir -p "$kuma/results"
docker build -t java-agent-eval:tracewise "$kuma"
