@echo off
echo ============================================
echo Testing Output Guardrails
echo ============================================
echo.

echo Test 1: Email Detection (should FAIL with 400 error)
echo.
curl -X POST http://localhost:8080/api/v1/content/generate ^
  -H "Content-Type: application/json" ^
  -d "{\"campaignType\":\"PROMOTIONAL\",\"tone\":\"FRIENDLY\",\"limitSegments\":true,\"includeEmoji\":true,\"prompt\":\"Contact us at support@example.com for deals\"}"

echo.
echo.
echo ============================================
timeout /t 2 /nobreak > nul

echo Test 2: Phone Number Detection (should FAIL with 400 error)
echo.
curl -X POST http://localhost:8080/api/v1/content/generate ^
  -H "Content-Type: application/json" ^
  -d "{\"campaignType\":\"REMINDER\",\"tone\":\"PROFESSIONAL\",\"limitSegments\":true,\"includeEmoji\":false,\"prompt\":\"Call 555-123-4567 to schedule appointment\"}"

echo.
echo.
echo ============================================
timeout /t 2 /nobreak > nul

echo Test 3: Profanity Detection (should FAIL with 400 error)
echo.
curl -X POST http://localhost:8080/api/v1/content/generate ^
  -H "Content-Type: application/json" ^
  -d "{\"campaignType\":\"PROMOTIONAL\",\"tone\":\"CASUAL\",\"limitSegments\":true,\"includeEmoji\":true,\"prompt\":\"This damn deal is freaking amazing\"}"

echo.
echo.
echo ============================================
timeout /t 2 /nobreak > nul

echo Test 4: Valid Content (should SUCCEED with 200 OK)
echo.
curl -X POST http://localhost:8080/api/v1/content/generate ^
  -H "Content-Type: application/json" ^
  -d "{\"campaignType\":\"PROMOTIONAL\",\"tone\":\"FRIENDLY\",\"limitSegments\":true,\"includeEmoji\":true,\"prompt\":\"Summer clearance sale with big savings on outdoor gear\"}"

echo.
echo.
echo ============================================
echo Expected Results:
echo Test 1-3: Should show error messages ✓
echo Test 4: Should show 3 variants ✓
echo ============================================
pause
