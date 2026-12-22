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

print_grep() {
  local status=0
  grep "$@" || status=$?
  if [[ "$status" -gt 1 ]]; then
    return "$status"
  fi
  return 0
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

forbid_or_true() {
  local file="$1"
  if [[ ! -f "$file" ]]; then
    report "missing gate file $file"
    return
  fi
  if grep -qE '\|\|[[:space:]]*true' "$file"; then
    report "gate weakening or-true short-circuit in ${file#"$ROOT"/}"
    print_grep -nE '\|\|[[:space:]]*true' "$file"
  fi
}

forbid_or_true "$ROOT/config/checkstyle/checkstyle.xml"
forbid_or_true "$ROOT/config/pmd/pmd-ruleset.xml"
forbid_or_true "$ROOT/.github/workflows/ci.yml"
forbid_or_true "$ROOT/scripts/check-java-redlines.sh"
while IFS= read -r pom_file; do
  forbid_or_true "$pom_file"
done < <(find "$ROOT" -name 'pom.xml' -not -path '*/target/*')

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
    print_grep -nE 'JdbcTemplate|NamedParameterJdbcTemplate|java\.sql\.(Connection|DriverManager|PreparedStatement|Statement)|DriverManager|PreparedStatement' "$file"
  fi
  if grep -nE 'import[[:space:]]+java\.sql\.' "$file" >/dev/null; then
    report "java.sql import outside allowlist in $file"
    print_grep -nE 'import[[:space:]]+java\.sql\.' "$file"
  fi
done < <(scan_java_main)

while IFS= read -r file; do
  if grep -nE '@SuppressWarnings|CHECKSTYLE:OFF|NOPMD' "$file" >/dev/null; then
    report "suppression is forbidden in $file"
    print_grep -nE '@SuppressWarnings|CHECKSTYLE:OFF|NOPMD' "$file"
  fi
  if grep -nE 'getRequestURI\(\)' "$file" >/dev/null && grep -nE '\.startsWith\(' "$file" >/dev/null; then
    report "raw getRequestURI startsWith match in $file"
  fi
done < <(scan_java_all)

python3 - "$ROOT" <<'PY'
import os, re, sys

root = sys.argv[1]
fail = False
METHOD = re.compile(
    r"(public|protected)\s+(static\s+)?(?:final\s+)?(?:<[^>]+>\s+)?"
    r"([\w.<>,?\[\]]+)\s+(\w+)\s*\(([^)]*)\)"
)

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

for dirpath, _, filenames in os.walk(root):
    norm = dirpath.replace("\\", "/")
    if "/src/main/java/" not in norm or "/target/" in norm:
        continue
    for name in filenames:
        if not (name.endswith("Controller.java") or name.endswith("Service.java")):
            continue
        path = os.path.join(dirpath, name)
        text = re.sub(r"\s+", " ", strip_comments(open(path, encoding="utf-8").read()))
        for match in METHOD.finditer(text):
            ret = match.group(3)
            params = match.group(5)
            method = match.group(4)
            if "Map<" in ret or "Map<" in params or re.search(r"\bMap\b", ret) or re.search(r"\bMap\b", params):
                print(f"REDLINE: Controller/Service Map in/out param in {path}#{method}")
                fail = True
sys.exit(1 if fail else 0)
PY
map_status=$?
if [[ "$map_status" -ne 0 ]]; then
  fail=1
fi

python3 - "$ROOT" "$ALLOWLIST" <<'PY'
import os, re, sys

root, allowlist_path = sys.argv[1], sys.argv[2]
allow = set()
if os.path.isfile(allowlist_path):
    allow = {line.strip() for line in open(allowlist_path, encoding="utf-8") if line.strip()}

MODEL_SUFFIXES = (
    "Dto.java", "DTO.java", "Vo.java", "VO.java", "Entity.java", "View.java",
    "Record.java", "Snapshot.java", "Properties.java", "Row.java",
    "Request.java", "Response.java",
)
MODEL_NAMES = {"ApiResponse.java", "ApiException.java"}
MODEL_PATH_MARKERS = ("/entity/", "/dto/", "/vo/", "/view/", "/model/")
LOMBOK_MODEL = re.compile(r"@(Getter|Setter|Data|Value|Builder)\b")
TYPE_DECL = re.compile(
    r"\b(?:(public|protected|private)\s+)?(?:static\s+)?(?:final\s+)?(class|record|interface|enum)\s+(\w+)"
)
SPRING_STEREOTYPE = re.compile(
    r"@(Service|Component|Configuration|RestController|Controller|Repository|Mapper|SpringBootApplication)\b"
)
ACCESSOR = re.compile(
    r"(public|protected)\s+(?!static\b)(?:final\s+)?(?:<[^>]+>\s+)?"
    r"(?:[\w.<>,?\[\]]+\s+)+(get|set|is)[A-Z]\w*\s*\("
)
INSTANCE_FIELD = re.compile(
    r"(private|protected|public)\s+(?!static\b)(?:final\s+)?(?:transient\s+)?(?:volatile\s+)?"
    r"(?:[\w.<>,?\[\]]+\s+)+\w+\s*[;=]"
)
METHOD_DECL = re.compile(
    r"(public|protected)\s+(static\s+)?(?:final\s+)?(?:<[^>]+>\s+)?"
    r"(?:[\w.<>,?\[\]]+\s+)+(\w+)\s*\("
)
OBJECT_METHODS = {"equals", "hashCode", "toString", "canEqual"}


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
        if text[i] in ('"', "'"):
            quote = text[i]
            out.append(quote)
            i += 1
            while i < n:
                out.append(text[i])
                if text[i] == "\\":
                    if i + 1 < n:
                        out.append(text[i + 1])
                        i += 2
                        continue
                if text[i] == quote:
                    i += 1
                    break
                i += 1
            continue
        out.append(text[i])
        i += 1
    return "".join(out)


def flatten(text):
    return re.sub(r"\s+", " ", strip_comments(text))


def class_names(text):
    return [match.group(3) for match in TYPE_DECL.finditer(strip_comments(text))]


def is_named_or_packaged_model(name, rel, text):
    if name.endswith(MODEL_SUFFIXES) or name in MODEL_NAMES:
        return True
    if any(marker in rel for marker in MODEL_PATH_MARKERS):
        return True
    if LOMBOK_MODEL.search(text) is not None:
        return True
    if "@ConfigurationProperties" in text:
        return True
    if re.search(r"\brecord\s+\w+", text) is not None:
        return True
    nested = class_names(text)
    for nested_name in nested:
        if nested_name.endswith(tuple(suffix[:-5] for suffix in MODEL_SUFFIXES)):
            return True
    return False


def is_data_carrier(text):
    stripped = strip_comments(text)
    if SPRING_STEREOTYPE.search(stripped):
        return False
    if re.search(r"\b(interface|enum)\s+\w+", stripped) and not re.search(r"\b(class|record)\s+\w+", stripped):
        return False
    if "extends OncePerRequestFilter" in stripped or "implements Filter" in stripped:
        return False
    flat = flatten(text)
    if INSTANCE_FIELD.search(flat) is None:
        return False
    names = set(class_names(text))
    has_accessor = False
    for match in METHOD_DECL.finditer(flat):
        is_static = match.group(2) is not None
        method_name = match.group(3)
        if is_static or method_name in names or method_name in OBJECT_METHODS:
            continue
        if re.match(r"(get|set|is)[A-Z]", method_name):
            has_accessor = True
            continue
        return False
    return has_accessor


def is_model(name, rel, text):
    return is_named_or_packaged_model(name, rel, text) or is_data_carrier(text)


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
        text = open(path, encoding="utf-8").read()
        model = is_model(name, rel, text)
        if not model:
            continue
        # Allowlist only exempts JDBC wrappers. Model getters stay in scope even if listed.
        flat = flatten(text)
        if ACCESSOR.search(flat):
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
    print_grep -nF '${' "$file"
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
      secret_status=0
      grep -nE '(password|token|secret):[[:space:]]*[^$[:space:]#][^[:space:]]*' "$file" | grep -v '\${' || secret_status=$?
      if [[ "$secret_status" -gt 1 ]]; then
        exit "$secret_status"
      fi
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

python3 - "$ROOT" <<'PY'
import os, re, sys

root = sys.argv[1]
fail = False

STANDARD_SUFFIX = {
    "Controller.java": "/controller/",
    "Request.java": "/model/request/",
    "DTO.java": "/model/dto/",
    "VO.java": "/model/vo/",
    "Entity.java": "/model/entity/",
    "Mapper.java": "/mapper/",
    "Configuration.java": "/config/",
    "Properties.java": "/config/",
}
WEB_SUFFIXES = ("Filter.java", "ArgumentResolver.java", "ExceptionHandler.java")
SERVICE_NAMES = (
    "Service.java",
    "Store.java",
    "Hasher.java",
    "Generator.java",
)
ENUM_MARK = "/enums/"
UNBOUNDED_FIELD = re.compile(
    r"^(?!(?:private|protected|public)\b)"
    r"(?:static\s+)?(?:final\s+)?(?:transient\s+)?(?:volatile\s+)?"
    r"(HashMap|LinkedHashMap|HashSet|LinkedHashSet|CopyOnWriteArrayList|ArrayList|LinkedList)\s*<"
)
TOP_LEVEL_TYPE = re.compile(
    r"(?m)^(?:public\s+|protected\s+|private\s+)?"
    r"(?:abstract\s+|final\s+|static\s+|sealed\s+|non-sealed\s+)*"
    r"(?:class|interface|enum|record)\s+\w+"
)

def report(msg):
    global fail
    print(f"REDLINE: {msg}")
    fail = True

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

def count_top_level_types(text):
    stripped = strip_comments(text)
    depth = 0
    count = 0
    i = 0
    n = len(stripped)
    while i < n:
        ch = stripped[i]
        if ch == "{":
            depth += 1
        elif ch == "}":
            depth = max(0, depth - 1)
        elif depth == 0:
            match = TOP_LEVEL_TYPE.match(stripped, i)
            if match and (i == 0 or stripped[i - 1] == "\n"):
                count += 1
                i = match.end()
                continue
        i += 1
    return count

def has_package_private_unbounded_field(text):
    stripped = strip_comments(text)
    depth = 0
    for raw_line in stripped.splitlines():
        line = raw_line.strip()
        if depth == 1 and UNBOUNDED_FIELD.search(line) and "(" not in line.split("=")[0]:
            return True
        depth += raw_line.count("{") - raw_line.count("}")
        if depth < 0:
            depth = 0
    return False

def finally_blocks(text):
    blocks = []
    start = 0
    while True:
        idx = text.find("finally", start)
        if idx < 0:
            break
        brace = text.find("{", idx)
        if brace < 0:
            break
        depth = 0
        i = brace
        while i < len(text):
            if text[i] == "{":
                depth += 1
            elif text[i] == "}":
                depth -= 1
                if depth == 0:
                    blocks.append(text[brace : i + 1])
                    start = i + 1
                    break
            i += 1
        else:
            break
    return blocks

def thread_local_set_without_finally_cleanup(text):
    if "WalletShardContext.setUserId" not in text and not re.search(r"ThreadLocal\s*<", text):
        return False
    if "WalletShardContext.setUserId" not in text and ".set(" not in text:
        return False
    if "WalletShardContext.setUserId" in text or (
        "ThreadLocal" in text and ".set(" in text and "class " in text and "setUserId" not in text
    ):
        blocks = finally_blocks(text)
        if not blocks:
            return "WalletShardContext.setUserId" in text
        cleaned = any(".remove()" in block or ".clear()" in block or "WalletShardContext.clear()" in block for block in blocks)
        return not cleaned
    return False

def module_root_package_dir(src_main):
    cur = src_main
    while True:
        try:
            entries = os.listdir(cur)
        except FileNotFoundError:
            return None
        dirs = [name for name in entries if os.path.isdir(os.path.join(cur, name))]
        javas = [name for name in entries if name.endswith(".java")]
        if javas or len(dirs) != 1:
            return cur
        cur = os.path.join(cur, dirs[0])
    return None

for dirpath, dirnames, filenames in os.walk(root):
    norm = dirpath.replace("\\", "/")
    if "/target/" in norm or not norm.endswith("/src/main/java"):
        continue
    root_pkg = module_root_package_dir(dirpath)
    if root_pkg is None:
        continue
    for name in os.listdir(root_pkg):
        path = os.path.join(root_pkg, name)
        if not name.endswith(".java") or not os.path.isfile(path):
            continue
        if name == "package-info.java" or name.endswith("Application.java"):
            continue
        rel = os.path.relpath(path, root).replace("\\", "/")
        report(f"module root package must not contain scattered types: {rel}")


for dirpath, _, filenames in os.walk(root):
    norm = dirpath.replace("\\", "/")
    if "/target/" in norm:
        continue
    for name in filenames:
        path = os.path.join(dirpath, name)
        rel = os.path.relpath(path, root).replace("\\", "/")
        if name.endswith(".java") and "/src/main/java/" in rel:
            unix = "/" + rel
            for suffix, marker in STANDARD_SUFFIX.items():
                if name.endswith(suffix) and marker not in unix:
                    report(f"nonstandard package path for {rel}")
            if name.endswith(WEB_SUFFIXES) and "/web/" not in unix:
                report(f"web type must live under /web/: {rel}")
            if name.endswith("Service.java") and "/service/" not in unix:
                report(f"service type must live under /service/: {rel}")
            text = open(path, encoding="utf-8").read()
            if re.search(r"\benum\s+\w+", text) and ENUM_MARK not in unix and "/package-info.java" not in unix:
                # boot applications are not enums
                if "enum " in text.split("class ")[0] or re.search(r"^public enum ", text, re.M):
                    if ENUM_MARK not in unix:
                        report(f"enum must live under /enums/: {rel}")
            if re.search(r"\b(InMemory\w*|Memory\w*Store)\b", text) or "allow-memory-store" in text:
                report(f"production memory store is forbidden in {rel}")
            if "ConcurrentHashMap" in text:
                report(f"unbounded business ConcurrentHashMap is forbidden in {rel}")
            if re.search(
                r"(private|protected|public)\s+(static\s+)?(final\s+)?(HashMap|LinkedHashMap|HashSet|LinkedHashSet|CopyOnWriteArrayList|ArrayList|LinkedList)\s*<",
                text,
            ):
                report(f"unbounded member collection is forbidden in {rel}")
            if has_package_private_unbounded_field(text):
                report(f"unbounded package-private member collection is forbidden in {rel}")
            if "ConcurrentHashMap.newKeySet" in text:
                report(f"unbounded ConcurrentHashMap.newKeySet is forbidden in {rel}")
            if re.search(r"Executors\.new(Fixed|Cached|Single|Scheduled)", text):
                report(f"unbounded executor factory is forbidden in {rel}")
            if "new LinkedBlockingQueue<>()" in text or "new LinkedBlockingQueue()" in text:
                report(f"unbounded LinkedBlockingQueue is forbidden in {rel}")
            if "ThreadLocal" in text and ".remove()" not in text:
                report(f"ThreadLocal must be removed in {rel}")
            if "WalletShardContext.setUserId" in text and "finally" not in text:
                report(f"ThreadLocal must be removed in finally in {rel}")
            if thread_local_set_without_finally_cleanup(text):
                report(f"ThreadLocal must be removed in finally in {rel}")
            if "@SneakyThrows" in text:
                report(f"@SneakyThrows is forbidden in {rel}")
            if count_top_level_types(text) > 1:
                report(f"multiple top-level types in {rel}")
            if '.getMethod("getObject")' in text or ".getMethod(\"getObject\")" in text:
                report(f"reflective getObject is forbidden in {rel}")
            if "Proxy.newProxyInstance" in text:
                report(f"dynamic proxy dispatch is forbidden in {rel}")
            for match in re.finditer(r"/\*\*\s*([A-Za-z_][A-Za-z0-9_]*)。\s*\*/", text):
                report(f"variable-name echo comment in {rel}: {match.group(1)}")
        if name == "pom.xml" and "/game-common/" in rel.replace("\\", "/"):
            text = open(path, encoding="utf-8").read()
            if "spring-web" in text:
                report("game-common must not depend on spring-web")
        if name.endswith((".yml", ".yaml")) and "/src/main/" in rel:
            text = open(path, encoding="utf-8").read()
            if "allow-memory-store" in text:
                report(f"allow-memory-store is forbidden in main config {rel}")

sys.exit(1 if fail else 0)
PY
package_status=$?
if [[ "$package_status" -ne 0 ]]; then
  fail=1
fi

if [[ "$fail" -ne 0 ]]; then
  echo "check-java-redlines.sh failed"
  exit 1
fi
echo "check-java-redlines.sh passed"
exit 0
