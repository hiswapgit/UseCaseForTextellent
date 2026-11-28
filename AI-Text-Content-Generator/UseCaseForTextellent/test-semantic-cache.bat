@echo off
echo ============================================
echo Testing Semantic Cache
echo ============================================
echo.

echo Test 1: First request (Cache MISS - should take 3-5 seconds)
echo Prompt: "50%% off winter sale ends today"
echo.
curl -X POST http://localhost:8080/api/v1/content/generate ^
  -H "Content-Type: application/json" ^
  -d "{\"campaignType\":\"PROMOTIONAL\",\"tone\":\"FRIENDLY\",\"limitSegments\":true,\"includeEmoji\":true,\"prompt\":\"50%% off winter sale ends today\"}"

echo.
echo.
echo Waiting 3 seconds...
timeout /t 3 /nobreak > nul
echo.

echo Test 2: Similar request (Cache HIT - should be INSTANT!)
echo Prompt: "Winter sale ending today with 50%% discount"
echo.
curl -X POST http://localhost:8080/api/v1/content/generate ^
  -H "Content-Type: application/json" ^
  -d "{\"campaignType\":\"PROMOTIONAL\",\"tone\":\"FRIENDLY\",\"limitSegments\":true,\"includeEmoji\":true,\"prompt\":\"Winter sale ending today with 50%% discount\"}"

echo.
echo.
echo ============================================
echo Compare the two responses above:
echo - If SAME content = Cache is working! ✓
echo - If Test 2 was instant = Cache hit! ✓
echo ============================================
pause
