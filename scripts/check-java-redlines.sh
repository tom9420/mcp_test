#!/usr/bin/env bash
# Fail-closed Java redline scan. Hits exit non-zero.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

fail=0
report() {
  echo "REDLINE: $*"
  fail=1
}

scan_java_main() {
  find "$ROOT" -path '*/src/main/java/*' -name '*.java' -not -path '*/target/*'
}

while IFS= read -r file; do
  if grep -q 'REDLINE-ALLOW' "$file"; then
    continue
  fi
  if grep -nE 'JdbcTemplate|NamedParameterJdbcTemplate|java\.sql\.(Connection|DriverManager|PreparedStatement|Statement)|DriverManager|PreparedStatement' "$file" >/dev/null; then
    report "bare JDBC or JdbcTemplate in $file"
    grep -nE 'JdbcTemplate|NamedParameterJdbcTemplate|java\.sql\.(Connection|DriverManager|PreparedStatement|Statement)|DriverManager|PreparedStatement' "$file" || true
  fi
done < <(scan_java_main)

while IFS= read -r file; do
  base="$(basename "$file")"
  case "$base" in
    *Record.java|*Snapshot.java|*Properties.java|*Dto.java|*DTO.java|*Vo.java|*VO.java|*Entity.java|ApiResponse.java|ApiException.java)
      if grep -nE '^[[:space:]]*public[[:space:]]+[A-Za-z0-9_.<>, ?]+[[:space:]]+(get|set|is)[A-Z][A-Za-z0-9_]*[[:space:]]*\(' "$file" >/dev/null; then
        report "hand-written getter/setter in $file"
        grep -nE '^[[:space:]]*public[[:space:]]+[A-Za-z0-9_.<>, ?]+[[:space:]]+(get|set|is)[A-Z][A-Za-z0-9_]*[[:space:]]*\(' "$file" || true
      fi
      ;;
  esac
done < <(scan_java_main)

while IFS= read -r file; do
  if grep -niE 'select[[:space:]]+\*' "$file" >/dev/null; then
    report "SELECT * in $file"
    grep -niE 'select[[:space:]]+\*' "$file" || true
  fi
  if grep -nF '${' "$file" >/dev/null; then
    report "MyBatis XML must not use \${} in $file"
    grep -nF '${' "$file" || true
  fi
done < <(find "$ROOT" -path '*/src/main/*' \( -name '*.xml' \) -not -path '*/target/*')

while IFS= read -r file; do
  if grep -nE 'dev-only-change-me' "$file" >/dev/null; then
    report "hard-coded default secret in $file"
    grep -nE 'dev-only-change-me' "$file" || true
  fi
done < <(find "$ROOT" \( -path '*/src/main/*' -o -path '*/src/main/resources/*' \) \( -name '*.java' -o -name '*.yml' -o -name '*.yaml' -o -name '*.properties' \) -not -path '*/target/*')

if [[ "$fail" -ne 0 ]]; then
  echo "check-java-redlines.sh failed"
  exit 1
fi
echo "check-java-redlines.sh passed"
exit 0
