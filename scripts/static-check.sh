#!/usr/bin/env bash
# Cloud/headless checks for the scaffold. Does not require business code.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

mvn -q -DskipTests=false test

if command -v checkstyle >/dev/null 2>&1; then
  checkstyle -c "$ROOT/config/checkstyle/checkstyle.xml" $(find "$ROOT" -name '*.java' -not -path '*/target/*')
else
  echo "checkstyle CLI not installed; skipped"
  exit 1
fi

if command -v pmd >/dev/null 2>&1; then
  pmd check -d "$ROOT" -R category/java/bestpractices.xml,category/java/errorprone.xml,category/java/security.xml -f text
else
  echo "pmd CLI not installed; skipped"
  exit 1
fi

if command -v gitleaks >/dev/null 2>&1; then
  gitleaks detect --source "$ROOT" --no-git -v
else
  echo "gitleaks not installed; skipped"
  exit 1
fi

if command -v trivy >/dev/null 2>&1; then
  trivy fs --severity HIGH,CRITICAL --exit-code 1 "$ROOT"
else
  echo "trivy not installed; skipped"
  exit 1
fi
