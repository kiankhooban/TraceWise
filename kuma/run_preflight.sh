#!/usr/bin/env bash
# Live local check: runs preflight.py in the image with the real model (Claude Haiku) and PREFLIGHT_INPUTS.
#   export PREFLIGHT_INPUTS='["Why is account C1037 risky?", "Which case is that alert in?"]'
#   kuma/run_preflight.sh [image]     (default java-agent-eval:tracewise)
# The Anthropic key is read by name from ../.env and never printed.
set -euo pipefail
cd "$(dirname "$0")"
: "${PREFLIGHT_INPUTS:?set PREFLIGHT_INPUTS to a JSON array of 1 to 10 questions}"
export ANTHROPIC_API_KEY="$(awk 'index($0,"ANTHROPIC_API_KEY=")==1{print substr($0,19)}' ../.env)"
mkdir -p results
docker run --rm -e PREFLIGHT_INPUTS -e ANTHROPIC_API_KEY \
  --mount "type=bind,source=$PWD/results,target=/results" "${1:-java-agent-eval:tracewise}" python preflight.py
