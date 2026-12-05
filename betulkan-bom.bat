@echo off
REM ============================================================
REM  PEMBETULAN: buang BOM UTF-8 (\ufeff) pada awal fail .java
REM  Punca: PowerShell Set-Content menulis semula fail dengan BOM.
REM  Letak fail ini di FOLDER ROOT projek (sebelah pom.xml)
REM  Kemudian double-click fail ini.
REM  Aplikasi mesti TIDAK sedang berjalan.
REM ============================================================
setlocal enabledelayedexpansion
cd /d "%~dp0"

echo.
echo [1/3] Semak projek...
if not exist "pom.xml" (
    echo RALAT: pom.xml tidak dijumpai. Letak fail ini di folder root projek.
    pause & exit /b 1
)
if not exist "src\main\java" (
    echo RALAT: folder src\main\java tidak dijumpai.
    pause & exit /b 1
)
echo OK.

echo [2/3] Buang BOM UTF-8 pada semua fail .java...
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$count=0; $files = Get-ChildItem -Recurse -File -Path .\src\main\java -Filter *.java -ErrorAction SilentlyContinue;" ^
  "foreach ($f in $files) { $bytes = [System.IO.File]::ReadAllBytes($f.FullName); if ($bytes.Length -ge 3 -and $bytes[0] -eq 0xEF -and $bytes[1] -eq 0xBB -and $bytes[2] -eq 0xBF) { $rest = New-Object byte[] ($bytes.Length - 3); [Array]::Copy($bytes,3,$rest,0,$rest.Length); [System.IO.File]::WriteAllBytes($f.FullName, $rest); $count++ } };" ^
  "Write-Host ('  ' + $count + ' fail dibetulkan.')"
if errorlevel 1 ( echo RALAT: PowerShell gagal. & pause & exit /b 1 )

echo [3/3] Siap.
echo.
echo  Sekarang jalankan semula:
echo  mvn clean spring-boot:run
echo.
pause
