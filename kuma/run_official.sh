#!/usr/bin/env bash
# Runs official KUMA Cases one after another (default 10), stopping at the first failure. Keys come from the
# git-ignored kuma/.kuma.env (KUMA_API_KEY) and .env (ANTHROPIC_API_KEY); they are passed to Docker by name only.
set -u
cd "$(dirname "$0")"
n=${1:-10}
set -a; . ./.kuma.env; set +a
export ANTHROPIC_API_KEY="$(awk 'index($0,"ANTHROPIC_API_KEY=")==1{print substr($0,19)}' ../.env)"
export KUMA_MAX_STEPS=${KUMA_MAX_STEPS:-3}
mkdir -p results/logs
for i in $(seq 1 "$n"); do
  log=results/logs/case-$(date +%Y%m%d-%H%M%S).log
  docker run --rm -e KUMA_API_KEY -e ANTHROPIC_API_KEY -e KUMA_MAX_STEPS \
    --mount "type=bind,source=$PWD/results,target=/results" java-agent-eval:tracewise > "$log" 2>&1
  code=$?
  echo "case $i exit $code $(grep -o 'Run state: [a-z_]*' "$log" | tail -1) $(grep -o 'run_[0-9a-f]\{32\}' "$log" | head -1) $log"
  [ $code -eq 0 ] || exit $code
done
