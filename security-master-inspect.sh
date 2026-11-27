#!/bin/bash

set -u

REPORT="security-inspection-report.txt"

{
echo "================================================"
echo " ENTERPRISE SMART ATS - SECURITY INSPECTION"
echo "================================================"
echo "Date: $(date)"
echo ""

echo "========== 1. MAVEN DEPENDENCIES =========="
grep -n -A5 -B2 -E 'spring-boot-starter|spring-security|jjwt|java.version' pom.xml

echo ""
echo "========== 2. USER DTO =========="
cat src/main/java/com/smartats/enterprise/dto/UserDTO.java

echo ""
echo "========== 3. USER SERVICE INTERFACE =========="
cat src/main/java/com/smartats/enterprise/service/UserService.java

echo ""
echo "========== 4. USER CONTROLLER =========="
cat src/main/java/com/smartats/enterprise/controller/UserController.java

echo ""
echo "========== 5. USER SERVICE IMPLEMENTATION =========="
cat src/main/java/com/smartats/enterprise/service/impl/UserServiceImpl.java

echo ""
echo "========== 6. SECURITY-RELATED EXISTING FILES =========="
find src/main/java -type f | grep -Ei 'security|jwt|auth|filter' || true

echo ""
echo "========== 7. ALL API ENDPOINT MAPPINGS =========="
grep -RniE '@(RequestMapping|GetMapping|PostMapping|PutMapping|DeleteMapping|PatchMapping)' \
src/main/java/com/smartats/enterprise/controller || true

echo ""
echo "========== 8. FRONTEND FETCH REQUESTS =========="
grep -RniE 'fetch\\(|XMLHttpRequest|API_BASE_URL|sessionStorage' \
frontend/js frontend/pages --include='*.js' --include='*.html' || true

echo ""
echo "========== 9. FRONTEND SCRIPT REFERENCES =========="
grep -Rni '<script' frontend --include='*.html' || true

echo ""
echo "========== 10. REGISTRATION ROLE OPTIONS =========="
grep -Rni -A8 -B4 'id="role"' frontend --include='*.html' || true

echo ""
echo "========== 11. APPLICATION CONFIGURATION =========="
grep -v -E 'password|secret|token|key' \
src/main/resources/application.properties 2>/dev/null || true

echo ""
echo "========== 12. EXISTING BACKUPS =========="
find . -maxdepth 1 -type d -name 'security-backup-*' -print

echo ""
echo "========== 13. CURRENT BUILD CHECK =========="
./mvnw -q -DskipTests compile
if [ $? -eq 0 ]; then
    echo "PASS: Current backend compiles"
else
    echo "FAIL: Current backend compilation failed"
fi

echo ""
echo "================================================"
echo " SECURITY INSPECTION COMPLETED"
echo "================================================"

} > "$REPORT" 2>&1

echo "Inspection completed."
echo "Report saved as: $REPORT"
echo ""
echo "Next command:"
echo "cat $REPORT"
