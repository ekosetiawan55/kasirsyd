#!/usr/bin/env bash
# Build lokal yang aman untuk filesystem tanpa bit eksekutif (mis. mount SDCard/FUSE).
set -euo pipefail
cd "$(dirname "$0")"
bash gradlew "$@"
