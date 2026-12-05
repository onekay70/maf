@echo off
REM ============================================================
REM  Tukar pakej com.example.myapp -> com.samara.myapp
REM  Letak fail ini di FOLDER ROOT projek (sebelah pom.xml)
REM  Kemudian double-click fail ini.
REM  Aplikasi mesti TIDAK sedang berjalan.
REM ============================================================
setlocal enabledelayedexpansion
cd /d "%~dp0"

echo.
echo [1/6] Semak projek...
if not exist "pom.xml" (
    echo RALAT: pom.xml tidak dijumpai. Letak fail ini di folder root projek.
    pause & exit /b 1
)
if exist "src\main\java\com\samara\myapp" (
    echo RALAT: pakej com.samara.myapp sudah wujud. Tiada perubahan dibuat.
    pause & exit /b 1
)
if not exist "src\main\java\com\example\myapp" (
    echo RALAT: pakej com.example.myapp tidak dijumpai. Tiada perubahan dibuat.
    pause & exit /b 1
)
echo OK.

echo [2/6] Bina folder pakej baharu...
mkdir "src\main\java\com\samara" 2>nul
if errorlevel 1 ( echo RALAT: gagal bina folder. & pause & exit /b 1 )

echo [3/6] Alihkan folder projek...
move "src\main\java\com\example\myapp" "src\main\java\com\samara\myapp" >nul
if errorlevel 1 ( echo RALAT: gagal alihkan folder. & pause & exit /b 1 )
rmdir "src\main\java\com\example" 2>nul
echo OK.

echo [4/6] Tukar teks com.example -> com.samara dalam semua fail...
REM  Guna PowerShell (sedia ada pada Windows 10/11) untuk UTF-8 dan semua jenis fail
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$files = Get-ChildItem -Recurse -File -Path .\src,.\pom.xml -ErrorAction SilentlyContinue | Where-Object { $_.FullName -notmatch '\\target\\' };" ^
  "foreach ($f in $files) { $t = Get-Content -LiteralPath $f.FullName -Raw -Encoding UTF8; if ($t -match 'com\.example|com/example') { $n = $t -replace 'com\.example','com.samara' -replace 'com/example','com/samara'; Set-Content -LiteralPath $f.FullName -Value $n -Encoding UTF8 -NoNewline; Write-Host ('  ' + $f.FullName) } }"
if errorlevel 1 ( echo RALAT: PowerShell gagal. & pause & exit /b 1 )

echo [5/6] Semak tinggalan...
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$c = Get-ChildItem -Recurse -File -Path .\src,.\pom.xml -ErrorAction SilentlyContinue | Where-Object { $_.FullName -notmatch '\\target\\' } | Select-String -Pattern 'com\.example|com/example' -SimpleMatch:$false -ErrorAction SilentlyContinue;" ^
  "if ($c) { $c | ForEach-Object { Write-Host ('  ' + $_.Path + ':' + $_.LineNumber + ': ' + $_.Line.Trim()) }; exit 1 } else { Write-Host 'OK - tiada tinggalan.' }"
if errorlevel 1 ( echo RALAT: masih ada tinggalan di atas. Betulkan secara manual. & pause & exit /b 1 )

echo [6/6] Siap.
echo.
echo  - Pakej ditukar: com.example.myapp -^> com.samara.myapp
echo  - Semak dan jalankan: mvn clean spring-boot:run
echo.
echo Jika Maven tidak dijumpai, guna: .\mvnw.cmd clean spring-boot:run
echo.
pause
