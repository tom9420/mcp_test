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

ALLOWLIST="$ROOT/config/redline-allowlist.txt"
if [[ ! -f "$ALLOWLIST" ]]; then
  report "missing config/redline-allowlist.txt"
fi

is_allowlisted() {
  local file="$1"
  local rel="${file#"$ROOT"/}"
  grep -qxF "$rel" "$ALLOWLIST"
}

scan_java_main() {
  find "$ROOT" -path '*/src/main/java/*' -name '*.java' -not -path '*/target/*'
}

scan_java_all() {
  find "$ROOT" \( -path '*/src/main/java/*' -o -path '*/src/test/java/*' \) -name '*.java' -not -path '*/target/*'
}

require_gate_flag() {
  local file="$1"
  local pattern="$2"
  local message="$3"
  if ! grep -qE "$pattern" "$file"; then
    report "$message"
  fi
}

forbid_gate_flag() {
  local file="$1"
  local pattern="$2"
  local message="$3"
  if grep -qE "$pattern" "$file"; then
    report "$message"
  fi
}

require_gate_flag "$ROOT/config/checkstyle/checkstyle.xml" \
  'ignoreNumbers" value="-1, 0, 1"' \
  "MagicNumber ignoreNumbers must stay -1, 0, 1"
require_gate_flag "$ROOT/config/checkstyle/checkstyle.xml" \
  'ignoreFieldDeclaration" value="false"' \
  "MagicNumber ignoreFieldDeclaration must be false"
require_gate_flag "$ROOT/config/checkstyle/checkstyle.xml" \
  'ignoreAnnotation" value="false"' \
  "MagicNumber ignoreAnnotation must be false"
require_gate_flag "$ROOT/config/checkstyle/checkstyle.xml" \
  'ignoreHashCodeMethod" value="false"' \
  "MagicNumber ignoreHashCodeMethod must be false"
require_gate_flag "$ROOT/config/checkstyle/checkstyle.xml" \
  'illegalPkgs" value="org.springframework.jdbc.core"' \
  "IllegalImport must ban org.springframework.jdbc.core"
forbid_gate_flag "$ROOT/config/checkstyle/checkstyle.xml" \
  'ignoreFieldDeclaration" value="true"|ignoreAnnotation" value="true"|ignoreHashCodeMethod" value="true"' \
  "MagicNumber ignore flags must not be relaxed"
forbid_gate_flag "$ROOT/pom.xml" \
  'failOnViolation>false|failsOnError>false|violationSeverity>warning' \
  "Maven gate plugins must fail the build"
forbid_gate_flag "$ROOT/.github/workflows/ci.yml" \
  'mvn -q' \
  "CI must not hide Maven logs with mvn -q"
forbid_gate_flag "$ROOT/config/pmd/pmd-ruleset.xml" \
  'failOnViolation>false' \
  "PMD must fail on violation"

while IFS= read -r file; do
  rel="${file#"$ROOT"/}"
  if grep -q 'REDLINE-ALLOW' "$file" && ! is_allowlisted "$file"; then
    report "REDLINE-ALLOW is not bound to allowlist: $rel"
  fi
  if is_allowlisted "$file"; then
    continue
  fi
  if grep -nE 'JdbcTemplate|NamedParameterJdbcTemplate|java\.sql\.(Connection|DriverManager|PreparedStatement|Statement)|DriverManager|PreparedStatement' "$file" >/dev/null; then
    report "bare JDBC or JdbcTemplate in $file"
    grep -nE 'JdbcTemplate|NamedParameterJdbcTemplate|java\.sql\.(Connection|DriverManager|PreparedStatement|Statement)|DriverManager|PreparedStatement' "$file" || true
  fi
  if grep -nE 'import[[:space:]]+java\.sql\.' "$file" >/dev/null; then
    report "java.sql import outside allowlist in $file"
    grep -nE 'import[[:space:]]+java\.sql\.' "$file" || true
  fi
done < <(scan_java_main)

while IFS= read -r file; do
  if grep -nE '@SuppressWarnings|CHECKSTYLE:OFF|NOPMD' "$file" >/dev/null; then
    report "suppression is forbidden in $file"
    grep -nE '@SuppressWarnings|CHECKSTYLE:OFF|NOPMD' "$file" || true
  fi
  if grep -nE 'getRequestURI\(\)' "$file" >/dev/null && grep -nE '\.startsWith\(' "$file" >/dev/null; then
    report "raw getRequestURI startsWith match in $file"
  fi
done < <(scan_java_all)

python3 - "$ROOT" "$ALLOWLIST" <<'PY'
import os, re, sys
root, allowlist_path = sys.argv[1], sys.argv[2]
allow = set()
if os.path.isfile(allowlist_path):
    allow = {line.strip() for line in open(allowlist_path, encoding="utf-8") if line.strip()}
model_suffixes = (
    "Dto.java", "DTO.java", "Vo.java", "VO.java", "Entity.java", "View.java",
    "Record.java", "Snapshot.java", "Properties.java", "Row.java",
)
model_names = {"ApiResponse.java", "ApiException.java"}
getter = re.compile(
    r"(public|protected)\s+[\w.<>, ?\[\]]+\s+(get|set|is)[A-Z]\w*\s*\(",
    re.MULTILINE,
)
fail = False
for dirpath, _, filenames in os.walk(root):
    norm = dirpath.replace("\\", "/")
    if "/src/main/java/" not in norm or "/target/" in norm:
        continue
    for name in filenames:
        if not name.endswith(".java"):
            continue
        path = os.path.join(dirpath, name)
        rel = os.path.relpath(path, root).replace("\\", "/")
        if rel in allow:
            continue
        text = open(path, encoding="utf-8").read()
        is_model = (
            name.endswith(model_suffixes)
            or name in model_names
            or "/entity/" in rel
            or "/dto/" in rel
            or "/vo/" in rel
            or re.search(r"@(Getter|Setter|Data)\b", text) is not None
        )
        if not is_model:
            continue
        if getter.search(text):
            print(f"REDLINE: hand-written getter/setter in {path}")
            fail = True
sys.exit(1 if fail else 0)
PY
getter_status=$?
if [[ "$getter_status" -ne 0 ]]; then
  fail=1
fi

normalize_sql() {
  tr '\n' ' ' < "$1" | tr -s '[:space:]' ' '
}

while IFS= read -r file; do
  flat="$(normalize_sql "$file")"
  if echo "$flat" | grep -qiE 'select[[:space:]]+\*'; then
    report "SELECT * in $file"
  fi
  if echo "$flat" | grep -qiE 'limit[[:space:]]+[0-9]+[[:space:]]*,[[:space:]]*[0-9]+|offset[[:space:]]+[0-9]+'; then
    report "deep LIMIT/OFFSET in $file"
  fi
  if grep -nF '${' "$file" >/dev/null; then
    report "MyBatis XML must not use \${} in $file"
    grep -nF '${' "$file" || true
  fi
done < <(find "$ROOT" -path '*/src/main/*' -name '*.xml' -not -path '*/target/*')

while IFS= read -r file; do
  if grep -nE '@(Select|Update|Insert|Delete)\(' "$file" >/dev/null; then
    if grep -nF '${' "$file" >/dev/null; then
      report "MyBatis annotation must not use \${} in $file"
    fi
    flat="$(normalize_sql "$file")"
    if echo "$flat" | grep -qiE 'select[[:space:]]+\*'; then
      report "SELECT * in annotation SQL in $file"
    fi
    if echo "$flat" | grep -qiE 'limit[[:space:]]+[0-9]+[[:space:]]*,[[:space:]]*[0-9]+|offset[[:space:]]+[0-9]+'; then
      report "deep LIMIT/OFFSET in annotation SQL in $file"
    fi
  fi
done < <(scan_java_main)

while IFS= read -r file; do
  if grep -nE 'dev-only-change-me|password:[[:space:]]*[^$[:space:]].+|token:[[:space:]]*[^$[:space:]].+|secret:[[:space:]]*[^$[:space:]].+' "$file" >/dev/null; then
    if grep -nE 'password:[[:space:]]*\$\{|token:[[:space:]]*\$\{|secret:[[:space:]]*\$\{' "$file" >/dev/null; then
      :
    fi
    if grep -nE '(password|token|secret):[[:space:]]*[^$[:space:]#][^[:space:]]*' "$file" | grep -v '\${' >/dev/null; then
      report "hard-coded secret in $file"
      grep -nE '(password|token|secret):[[:space:]]*[^$[:space:]#][^[:space:]]*' "$file" | grep -v '\${' || true
    fi
  fi
  if grep -nE 'dev-only-change-me' "$file" >/dev/null; then
    report "hard-coded default secret in $file"
  fi
done < <(find "$ROOT" -path '*/src/main/*' \( -name '*.java' -o -name '*.yml' -o -name '*.yaml' -o -name '*.properties' \) -not -path '*/target/*')

python3 - "$ROOT" <<'PY'
import os, sys
root = sys.argv[1]
fail = False

def strip_comments(text):
    out = []
    i = 0
    n = len(text)
    while i < n:
        if text.startswith("//", i):
            while i < n and text[i] != "\n":
                i += 1
            continue
        if text.startswith("/*", i):
            end = text.find("*/", i + 2)
            i = n if end < 0 else end + 2
            continue
        out.append(text[i])
        i += 1
    return "".join(out)

def literals(text):
    found = []
    i = 0
    n = len(text)
    while i < n:
        if text[i] != '"':
            i += 1
            continue
        i += 1
        chars = []
        while i < n:
            ch = text[i]
            if ch == "\\":
                chars.append(text[i:i + 2])
                i += 2
                continue
            if ch == '"':
                i += 1
                break
            chars.append(ch)
            i += 1
        value = "".join(chars)
        if len(value) >= 12:
            found.append(value)
    return found

modules = {}
for dirpath, _, filenames in os.walk(root):
    norm = dirpath.replace("\\", "/")
    if "/src/main/java/" not in norm or "/target/" in norm:
        continue
    module = norm.split("/src/main/java/")[0]
    bucket = modules.setdefault(module, {})
    for name in filenames:
        if not name.endswith(".java"):
            continue
        path = os.path.join(dirpath, name)
        text = strip_comments(open(path, encoding="utf-8").read())
        for value in literals(text):
            bucket[value] = bucket.get(value, 0) + 1
for module, bucket in modules.items():
    for value, count in bucket.items():
        if count > 1:
            print(f"REDLINE: duplicate magic string \"{value}\" in {module}")
            fail = True
sys.exit(1 if fail else 0)
PY
py_status=$?
if [[ "$py_status" -ne 0 ]]; then
  fail=1
fi

if [[ "$fail" -ne 0 ]]; then
  echo "check-java-redlines.sh failed"
  exit 1
fi
echo "check-java-redlines.sh passed"
exit 0
