#!/usr/bin/env bash
# Cloud/headless checks. Uses custom Checkstyle/PMD rulesets, not google_checks or quickstart.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
export PATH="${HOME}/.local/bin:${PATH}"

mvn -q -DskipTests=false test
mvn -q -DskipTests -Dcheckstyle.skip=true -Dpmd.skip=true install
mvn -q checkstyle:check
mvn -q pmd:check
bash "$ROOT/scripts/check-java-redlines.sh"

if command -v gitleaks >/dev/null 2>&1; then
  gitleaks detect --source "$ROOT" --no-git -v
else
  echo "gitleaks not installed"
  exit 1
fi

if command -v trivy >/dev/null 2>&1; then
  trivy fs --severity HIGH,CRITICAL --exit-code 1 "$ROOT"
else
  echo "trivy not installed"
  exit 1
fi
