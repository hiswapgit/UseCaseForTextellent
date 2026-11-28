@echo off
echo ============================================
echo Building SMS Content Generator
echo ============================================
echo.

cd /d "%~dp0"
call mvnw.cmd clean compile -DskipTests

if %ERRORLEVEL% == 0 (
    echo.
    echo ============================================
    echo BUILD SUCCESS! No compilation errors.
    echo ============================================
) else (
    echo.
    echo ============================================
    echo BUILD FAILED! Check errors above.
    echo ============================================
)

pause
