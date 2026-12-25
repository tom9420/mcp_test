#!/usr/bin/env bash
# Fail-closed Vue redline scan for frontend/web-h5 and frontend/admin-web.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

fail=0
report() {
  echo "REDLINE: $*"
  fail=1
}

scan_src() {
  local app="$1"
  local src="$ROOT/frontend/$app/src"
  if [[ ! -d "$src" ]]; then
    report "missing frontend/$app/src"
    return
  fi

  while IFS= read -r -d '' file; do
    local rel="${file#"$ROOT"/}"
    case "$rel" in
      */__tests__/*|*.spec.ts|*.test.ts|*.spec.js|*.test.js) continue ;;
    esac

    if grep -nE 'mockData|fakeList|dummyUsers|hardcodedItems|placeholderRows' "$file" >/dev/null; then
      report "$rel contains demo fake data identifiers"
    fi
    if grep -nE '\bTODO\b|\bFIXME\b|\bXXX\b|\bPLACEHOLDER\b' "$file" >/dev/null; then
      report "$rel contains unfinished placeholder markers"
    fi
    if grep -nF 'return Promise.resolve(' "$file" >/dev/null; then
      report "$rel fakes async success with Promise.resolve"
    fi
    if grep -nE 'eslint-disable|stylelint-disable|@ts-ignore|@ts-nocheck|it\.skip|test\.skip|describe\.skip' "$file" >/dev/null; then
      report "$rel contains silent bypass markers"
    fi
    if grep -nE '/internal/|/api/internal/|X-Internal-Token' "$file" >/dev/null; then
      report "$rel exposes internal service boundary"
    fi
    if grep -nE '\bv-html\b|eval\(|new Function\(' "$file" >/dev/null; then
      report "$rel contains XSS-risk APIs"
    fi
    if grep -nE 'target="_blank"' "$file" | grep -v 'rel="noopener noreferrer"' >/dev/null; then
      report "$rel has target=_blank without rel=noopener noreferrer"
    fi
    if grep -nE '(userId|orderId|ledgerId|auditId|holdId|recordId)[[:space:]]*:[[:space:]]*number' "$file" >/dev/null; then
      report "$rel declares snowflake id as number"
    fi
    if grep -nE '\bdebugger\b|console\.log\(' "$file" >/dev/null; then
      report "$rel contains debug leftovers"
    fi
  done < <(find "$src" -type f \( -name '*.ts' -o -name '*.vue' -o -name '*.js' -o -name '*.css' \) -print0)

  if [[ -d "$src/views" ]]; then
    while IFS= read -r -d '' file; do
      local rel="${file#"$ROOT"/}"
      if grep -nE "from ['\"]axios['\"]|from ['\"]axios/|[^.]fetch\(" "$file" >/dev/null; then
        report "$rel in views/ must not call axios or fetch directly"
      fi
    done < <(find "$src/views" -type f \( -name '*.vue' -o -name '*.ts' \) -print0)
  fi

  while IFS= read -r -d '' file; do
    local rel="${file#"$ROOT"/}"
    if grep -q '<style' "$file" && ! grep -Eq '<style[^>]*(scoped|module)' "$file"; then
      report "$rel has unscoped <style>"
    fi
    local lines
    lines="$(wc -l < "$file")"
    if (( lines > 500 )); then
      report "$rel exceeds 500 lines"
    fi
  done < <(find "$src" -type f -name '*.vue' -print0)

  local env_file
  for env_file in "$ROOT/frontend/$app/.env" "$ROOT/frontend/$app/.env.example" "$ROOT/frontend/$app/.env.local"; do
    if [[ -f "$env_file" ]] && grep -nE '/internal/|/api/internal/|X-Internal-Token' "$env_file" >/dev/null; then
      report "${env_file#"$ROOT"/} exposes internal service boundary"
    fi
  done
}

scan_src "web-h5"
scan_src "admin-web"

if (( fail != 0 )); then
  echo "check-vue-redlines: failed"
  exit 1
fi

echo "check-vue-redlines: passed"
