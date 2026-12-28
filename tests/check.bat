
@echo off
setlocal EnableExtensions DisableDelayedExpansion
cd /d "%~dp0.."

set /a pass=0
set /a fail=0
set /a errors=0

echo ==============================
echo Simulator Test Results
echo ==============================

for /r tests %%F in (*.args) do call :check "%%~dpnF"
for /r tests %%F in (*.asm) do (
    if not exist "%%~dpnF.args" call :check "%%~dpnF"
)

echo ==============================
echo PASS: %pass%
echo FAIL: %fail%
echo ERROR: %errors%
echo ==============================

if not "%errors%"=="0" exit /b 1
if not "%fail%"=="0" exit /b 1
exit /b 0

:check
set "base=%~1"
set "name=%~n1"
set "args="
set "expectedExit=0"
set "expectedErr="

if not exist "%base%.expected" goto missing

if exist "%base%.args" goto readargs
set args="%base%.asm" --quiet
goto prepare

:readargs
set /p "args="<"%base%.args"

:prepare
setlocal EnableDelayedExpansion
set "args=!args:{ASM}="%base%.asm"!"

if exist "%base%.err" set /p "expectedErr="<"%base%.err"

if "!expectedErr:~0,5!"=="ERROR" set "expectedExit=1"
if "!expectedErr:~0,6!"=="Usage:" set "expectedExit=2"

if exist "%base%.in" (
    java -cp out simulator.Main !args! <"%base%.in" >"%base%.actual" 2>"%base%.stderr"
) else (
    java -cp out simulator.Main !args! <nul >"%base%.actual" 2>"%base%.stderr"
)

set "actualExit=!errorlevel!"

if not "!actualExit!"=="!expectedExit!" (
    echo FAIL: !name! - Exit code expected !expectedExit!, got !actualExit!
    goto failed
)

powershell -NoProfile -Command "$a=[IO.File]::ReadAllText($env:base+'.actual').Replace([string][char]13,''); $b=[IO.File]::ReadAllText($env:base+'.expected').Replace([string][char]13,''); if($a -cne $b){Write-Host 'Expected stdout:'; Write-Host $b; Write-Host 'Actual stdout:'; Write-Host $a; exit 1}"

if errorlevel 1 (
    echo FAIL: !name! - Output mismatch
    goto failed
)

if not exist "%base%.err" goto passed

powershell -NoProfile -Command "$e=$env:expectedErr; $lines=Get-Content -LiteralPath ($env:base+'.stderr'); if($e.StartsWith('ERROR')){$a=$lines | Where-Object {$_.StartsWith('ERROR [')} | Select-Object -First 1; if($a){$a=($a -split ':',2)[0]}}else{$a=$lines | Where-Object {$_.StartsWith('Usage:')} | Select-Object -First 1}; if($a -cne $e){Write-Host ('Expected: '+$e); Write-Host ('Actual: '+$a); exit 1}"

if errorlevel 1 (
    echo FAIL: !name! - Error message mismatch
    goto failed
)

:passed
echo PASS: !name!
endlocal
set /a pass+=1
goto cleanup

:failed
endlocal
set /a fail+=1
goto cleanup

:missing
echo ERROR: %name% - Missing expected file
set /a errors+=1
exit /b

:cleanup
del "%base%.actual" "%base%.stderr" 2>nul
exit /b
