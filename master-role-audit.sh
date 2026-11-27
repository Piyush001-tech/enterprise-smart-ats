#!/bin/bash

BASE_FRONT="http://localhost:5500"
BASE_API="http://localhost:8080"
PASS=0
WARN=0
FAIL=0
TMP_DIR=$(mktemp -d)

trap 'rm -rf "$TMP_DIR"' EXIT

pass() {
  echo "✅ PASS: $1"
  PASS=$((PASS+1))
}

warn() {
  echo "⚠️ WARNING: $1"
  WARN=$((WARN+1))
}

fail() {
  echo "❌ FAIL: $1"
  FAIL=$((FAIL+1))
}

check_url() {
  LABEL="$1"
  URL="$2"
  EXPECTED="$3"

  CODE=$(curl -sS --max-time 12 -o "$TMP_DIR/response" \
    -w "%{http_code}" "$URL" 2>/dev/null)

  if [ "$CODE" = "200" ] || [ "$CODE" = "204" ]; then
    if [ "$EXPECTED" = "admin" ]; then
      warn "$LABEL is accessible without authentication (HTTP $CODE)"
    else
      pass "$LABEL (HTTP $CODE)"
    fi
  elif [ "$CODE" = "401" ] || [ "$CODE" = "403" ]; then
    if [ "$EXPECTED" = "admin" ]; then
      pass "$LABEL requires authorization (HTTP $CODE)"
    else
      warn "$LABEL requires authorization (HTTP $CODE)"
    fi
  elif [ "$CODE" = "000" ]; then
    fail "$LABEL - server connection failed"
  else
    fail "$LABEL - HTTP $CODE"
  fi
}

echo ""
echo "================================================"
echo " ENTERPRISE SMART ATS - ROLE FUNCTIONAL AUDIT"
echo "================================================"
echo "Date: $(date)"
echo ""

echo "========== 1. CANDIDATE FRONTEND =========="

for PAGE in \
  dashboard.html \
  jobs.html \
  applications.html \
  interviews.html \
  upload-resume.html \
  login.html \
  register.html
do
  check_url "Candidate page: $PAGE" \
    "$BASE_FRONT/pages/$PAGE" "normal"
done

echo ""
echo "========== 2. RECRUITER FRONTEND =========="

for PAGE in \
  recruiter-dashboard.html \
  recruiter-jobs.html \
  recruiter-applications.html \
  recruiter-candidates.html \
  recruiter-interviews.html
do
  check_url "Recruiter page: $PAGE" \
    "$BASE_FRONT/pages/$PAGE" "normal"
done

echo ""
echo "========== 3. ADMIN FRONTEND =========="

check_url "Admin dashboard" \
  "$BASE_FRONT/pages/admin-dashboard.html" "normal"

echo ""
echo "========== 4. MAIN WEBSITE =========="

check_url "ATS home page" "$BASE_FRONT/" "normal"

echo ""
echo "========== 5. FRONTEND CSS =========="

for FILE in style.css recruiter.css admin.css blue-theme.css
do
  check_url "CSS: $FILE" "$BASE_FRONT/css/$FILE" "normal"
done

echo ""
echo "========== 6. FRONTEND JAVASCRIPT =========="

for FILE in \
  app.js \
  dashboard.js \
  jobs.js \
  applications.js \
  interviews.js \
  recruiter-common.js \
  recruiter-dashboard.js \
  recruiter-jobs.js \
  recruiter-applications.js \
  recruiter-candidates.js \
  recruiter-interviews.js \
  admin.js
do
  check_url "JavaScript: $FILE" "$BASE_FRONT/js/$FILE" "normal"
done

echo ""
echo "========== 7. BACKEND API - CANDIDATE =========="

check_url "Candidate API" "$BASE_API/api/candidates" "normal"
check_url "Resume API" "$BASE_API/api/resumes/candidate/2" "normal"
check_url "Candidate applications API" "$BASE_API/api/applications/candidate/2" "normal"

echo ""
echo "========== 8. BACKEND API - RECRUITER =========="

check_url "Jobs API" "$BASE_API/api/jobs" "normal"
check_url "Applications API" "$BASE_API/api/applications" "normal"
check_url "Interviews API" "$BASE_API/api/interviews" "normal"

echo ""
echo "========== 9. BACKEND API - ADMIN =========="

check_url "Admin overview API" "$BASE_API/api/admin/overview" "admin"
check_url "Admin users API" "$BASE_API/api/admin/users" "admin"

echo ""
echo "========== 10. ROLE AND API IMPLEMENTATION SCAN =========="

echo "Checking backend controllers and frontend role checks..."

if grep -RniE 'ADMIN|RECRUITER|CANDIDATE' frontend/js \
  --include="*.js" >/dev/null 2>&1; then
  pass "Frontend role references found"
else
  fail "Frontend role references not found"
fi

if grep -RniE '@(Get|Post|Put|Delete|Patch)Mapping' \
  src/main/java/com/smartats/enterprise/controller \
  --include="*.java" >/dev/null 2>&1; then
  pass "Backend request mappings found"
else
  fail "No backend request mappings found"
fi

if grep -RniE 'PasswordEncoder|BCryptPasswordEncoder' \
  src/main/java --include="*.java" >/dev/null 2>&1; then
  pass "Password encoder reference found"
else
  warn "Password encoder reference not found"
fi

if grep -RniE 'SecurityFilterChain|@PreAuthorize|@Secured|@EnableMethodSecurity' \
  src/main/java --include="*.java" >/dev/null 2>&1; then
  pass "Possible backend authorization configuration found - verify manually"
else
  warn "No obvious Spring Security authorization configuration found"
fi

echo ""
echo "========== 11. JAVASCRIPT SYNTAX =========="

if command -v node >/dev/null 2>&1; then
  JS_ERRORS=0

  while IFS= read -r FILE; do
    if ! node --check "$FILE" >/dev/null 2>&1; then
      echo "Syntax error: $FILE"
      node --check "$FILE"
      JS_ERRORS=$((JS_ERRORS+1))
    fi
  done < <(find frontend/js -name "*.js")

  if [ "$JS_ERRORS" -eq 0 ]; then
    pass "All JavaScript files passed syntax checks"
  else
    fail "$JS_ERRORS JavaScript syntax errors"
  fi
else
  warn "Node.js not installed; JavaScript syntax checks skipped"
fi

echo ""
echo "================================================"
echo "              FINAL AUDIT REPORT"
echo "================================================"
echo "PASSED:   $PASS"
echo "WARNINGS: $WARN"
echo "FAILED:   $FAIL"
echo "================================================"

if [ "$FAIL" -eq 0 ]; then
  echo "RESULT: No failed checks in this audit."
else
  echo "RESULT: Problems detected. Review failed checks."
fi

echo ""
echo "NOTE: HTTP checks do not prove that every feature works."
echo "Login, uploads, database writes and role permissions need"
echo "separate functional tests."
