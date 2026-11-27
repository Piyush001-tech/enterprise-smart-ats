#!/bin/bash

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$PROJECT_DIR" || exit 1

PASS=0
WARN=0
FAIL=0

pass() { echo "✅ PASS: $1"; PASS=$((PASS+1)); }
warn() { echo "⚠️ WARNING: $1"; WARN=$((WARN+1)); }
fail() { echo "❌ FAIL: $1"; FAIL=$((FAIL+1)); }

echo ""
echo "================================================"
echo "       ENTERPRISE SMART ATS - MASTER AUDIT"
echo "================================================"
echo "Project: $PROJECT_DIR"
echo "Date: $(date)"
echo ""

echo "========== 1. PROJECT STRUCTURE =========="

for item in \
  src/main/java \
  src/main/resources \
  frontend \
  frontend/css \
  frontend/js \
  frontend/pages \
  pom.xml \
  mvnw
do
  if [ -e "$item" ]; then
    pass "$item exists"
  else
    fail "$item is missing"
  fi
done

echo ""
echo "========== 2. JAVA SOURCE FILES =========="

JAVA_COUNT=$(find src/main/java -name "*.java" 2>/dev/null | wc -l | tr -d ' ')
echo "Java files found: $JAVA_COUNT"

if [ "$JAVA_COUNT" -gt 0 ]; then
  pass "Java source files detected"
else
  fail "No Java source files found"
fi

echo ""
echo "========== 3. MAVEN BUILD =========="

if [ -x "./mvnw" ]; then
  if ./mvnw -q -DskipTests package; then
    pass "Maven package and Java compilation"
  else
    fail "Maven build failed - inspect errors above"
  fi
else
  fail "Maven wrapper is not executable"
fi

echo ""
echo "========== 4. JAVASCRIPT SYNTAX =========="

if command -v node >/dev/null 2>&1; then
  JS_COUNT=0
  JS_ERRORS=0

  while IFS= read -r file; do
    JS_COUNT=$((JS_COUNT+1))
    if ! node --check "$file" >/dev/null 2>&1; then
      echo "JavaScript error: $file"
      node --check "$file"
      JS_ERRORS=$((JS_ERRORS+1))
    fi
  done < <(find frontend -type f -name "*.js")

  echo "JavaScript files checked: $JS_COUNT"

  if [ "$JS_ERRORS" -eq 0 ]; then
    pass "JavaScript syntax"
  else
    fail "$JS_ERRORS JavaScript file(s) have syntax errors"
  fi
else
  warn "Node.js is not installed; JavaScript syntax check skipped"
fi

echo ""
echo "========== 5. HTML VALIDATION =========="

python3 - <<'PY'
from pathlib import Path
from html.parser import HTMLParser

class Checker(HTMLParser):
    def error(self, message):
        raise ValueError(message)

files = list(Path("frontend").rglob("*.html"))
errors = []

for file in files:
    try:
        parser = Checker(convert_charrefs=True)
        parser.feed(file.read_text(errors="replace"))
        parser.close()
    except Exception as e:
        errors.append((file, str(e)))

print("HTML files checked:", len(files))

for file, error in errors:
    print("HTML ERROR:", file, error)

if errors:
    raise SystemExit(1)
PY

if [ $? -eq 0 ]; then
  pass "HTML parsing"
else
  fail "HTML parsing errors found"
fi

echo ""
echo "========== 6. CSS VALIDATION =========="

python3 - <<'PY'
from pathlib import Path
import re

files = list(Path("frontend").rglob("*.css"))
errors = []

for file in files:
    content = file.read_text(errors="replace")
    cleaned = re.sub(r'/\*.*?\*/', '', content, flags=re.S)
    cleaned = re.sub(r'"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'', '""', cleaned)

    if cleaned.count("{") != cleaned.count("}"):
        errors.append(str(file))

print("CSS files checked:", len(files))

for file in errors:
    print("CSS BRACE ERROR:", file)

if errors:
    raise SystemExit(1)
PY

if [ $? -eq 0 ]; then
  pass "CSS brace validation"
else
  fail "CSS brace mismatch found"
fi

echo ""
echo "========== 7. FRONTEND FILE COUNTS =========="

for extension in html css js; do
  COUNT=$(find frontend -type f -name "*.$extension" | wc -l | tr -d ' ')
  echo "$extension files: $COUNT"
done

echo ""
echo "========== 8. LOCAL HTML ASSET LINKS =========="

python3 - <<'PY'
from pathlib import Path
from html.parser import HTMLParser
from urllib.parse import urlparse, unquote

class Assets(HTMLParser):
    def __init__(self):
        super().__init__()
        self.links = []

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        for key in ("href", "src"):
            value = attrs.get(key)
            if value:
                self.links.append(value)

missing = []

for page in Path("frontend").rglob("*.html"):
    parser = Assets()
    try:
        parser.feed(page.read_text(errors="replace"))
    except Exception:
        continue

    for link in parser.links:
        link = link.strip()

        if not link or link.startswith(("#", "http://", "https://", "mailto:", "tel:", "data:", "javascript:")):
            continue

        path = unquote(urlparse(link).path)
        if not path:
            continue

        target = (page.parent / path).resolve()

        if not target.exists():
            missing.append((str(page), link))

print("HTML asset links checked.")

for page, link in missing:
    print("MISSING:", page, "->", link)

if missing:
    raise SystemExit(1)
PY

if [ $? -eq 0 ]; then
  pass "Local HTML asset links"
else
  fail "Missing local HTML assets found"
fi

echo ""
echo "========== 9. BLUE THEME COVERAGE =========="

THEME_COUNT=$(grep -Rl "blue-theme.css" frontend --include="*.html" | wc -l | tr -d ' ')
PAGE_COUNT=$(find frontend -type f -name "*.html" | wc -l | tr -d ' ')

echo "HTML pages: $PAGE_COUNT"
echo "Pages linking blue theme: $THEME_COUNT"

if [ "$THEME_COUNT" -eq "$PAGE_COUNT" ]; then
  pass "All HTML pages link blue-theme.css"
else
  warn "Some HTML pages may not link blue-theme.css"
  grep -L "blue-theme.css" $(find frontend -type f -name "*.html") 2>/dev/null
fi

echo ""
echo "========== 10. COMMON SECURITY CHECKS =========="

if grep -RniE 'password[[:space:]]*=[[:space:]]*["'\''][^"'\'']{4,}["'\'']|api[_-]?key[[:space:]]*=[[:space:]]*["'\''][^"'\'']+["'\'']|secret[[:space:]]*=[[:space:]]*["'\''][^"'\'']+["'\'']' \
  src frontend --include="*.java" --include="*.js" --include="*.html" --include="*.properties" \
  --exclude="*.backup" >/dev/null 2>&1; then
  warn "Possible hardcoded credentials detected. Review source files manually."
else
  pass "No obvious hardcoded credential patterns detected"
fi

if grep -RniE 'ddl-auto[[:space:]]*=[[:space:]]*create|ddl-auto[[:space:]]*=[[:space:]]*create-drop' \
  src/main/resources --include="*.properties" >/dev/null 2>&1; then
  warn "Database schema may be recreated on startup"
else
  pass "No create/create-drop database setting detected"
fi

echo ""
echo "========== 11. API CONTROLLER INVENTORY =========="

find src/main/java -type f -name "*Controller.java" | sort

echo ""
echo "========== 12. DATABASE CONFIGURATION =========="

if grep -q "spring.datasource.url" src/main/resources/application.properties 2>/dev/null; then
  pass "Database URL configuration found"
else
  warn "Database URL configuration not found in application.properties"
fi

echo ""
echo "================================================"
echo "                 AUDIT SUMMARY"
echo "================================================"
echo "PASSED:   $PASS"
echo "WARNINGS: $WARN"
echo "FAILED:   $FAIL"
echo "================================================"

if [ "$FAIL" -gt 0 ]; then
  echo "RESULT: ISSUES FOUND - review failed checks."
  exit 1
else
  echo "RESULT: BASIC PROJECT AUDIT COMPLETED."
  echo "Review warnings before deployment."
fi
