<#
.SYNOPSIS
  Starts the whole ReturnTrail demo: Reports (8081), Matching (8082), Recovery (8083),
  the AI service (8084, only if a Gemini key is set) and the website (5173).

.DESCRIPTION
  Needs: Java 21+, Node.js, and MySQL running on this machine. The three databases are created
  automatically. Settings come from the environment or the git-ignored .env file in the repository root:
    DB_USERNAME / DB_PASSWORD   MySQL login (default: root with an empty password)
    GEMINI_API_KEY              optional; without it matching uses the plain rule score
  A JWT_SECRET is generated once and saved to .env, so every service shares the same one.
  A service that is already running on its port is left alone.

.EXAMPLE
  .\scripts\start-all.ps1                      # start everything
  .\scripts\start-all.ps1 -DbPassword secret   # your MySQL root password
  .\scripts\start-all.ps1 -Seed                # also create the demo students and reports
  .\scripts\start-all.ps1 -Hidden              # no extra windows; logs go to the logs\ folder
  .\scripts\start-all.ps1 -Reset -Seed         # wipe all data and start with a clean demo (do this before recording)
#>
param(
    [string]$DbHost = 'localhost',
    [int]$DbPort = 3306,
    [string]$DbUser,
    [string]$DbPassword,
    [switch]$Seed,
    [switch]$Hidden,
    [switch]$Reset   # DELETES all students, reports, matches and requests, then starts clean
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

# ---------- settings from .env (never printed) ----------
$envFile = Join-Path $root '.env'
if (-not (Test-Path $envFile)) { New-Item -ItemType File -Path $envFile | Out-Null }
foreach ($line in Get-Content $envFile) {
    if ($line -match '^\s*#' -or $line -notmatch '=') { continue }
    $name, $value = $line -split '=', 2
    if (-not (Test-Path "Env:$($name.Trim())")) { Set-Item -Path "Env:$($name.Trim())" -Value $value.Trim().Trim('"').Trim("'") }
}
if (-not $DbUser)     { $DbUser = if ($env:DB_USERNAME) { $env:DB_USERNAME } else { 'root' } }
if (-not $DbPassword) { $DbPassword = if ($env:DB_PASSWORD) { $env:DB_PASSWORD } else { '' } }

# One JWT secret for all services, generated once and remembered
if (-not $env:JWT_SECRET) {
    $bytes = New-Object byte[] 48
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    $rng.GetBytes($bytes)   # works on Windows PowerShell 5.1 and PowerShell 7
    $env:JWT_SECRET = [Convert]::ToBase64String($bytes)
    Add-Content -Path $envFile -Value "JWT_SECRET=$($env:JWT_SECRET)"
    Write-Host 'Generated a JWT secret and saved it to .env'
}
if (-not $env:INTERNAL_SERVICE_TOKEN) { $env:INTERNAL_SERVICE_TOKEN = 'demo-internal-token' }

# ---------- checks ----------
foreach ($tool in 'java', 'node', 'npm') {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) { throw "$tool is not installed or not on PATH." }
}
$mysqlUp = (Test-NetConnection -ComputerName $DbHost -Port $DbPort -WarningAction SilentlyContinue -InformationLevel Quiet)
if (-not $mysqlUp) { throw "MySQL is not reachable on ${DbHost}:$DbPort. Start MySQL first (or pass -DbHost / -DbPort)." }

function Test-Port([int]$port) { [bool](Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue) }

if ($Reset) {
    # Only the three services that use the databases are stopped; the AI service and website can stay up.
    $mysql = (Get-Command mysql -ErrorAction SilentlyContinue).Source
    if (-not $mysql) { $mysql = Get-ChildItem 'C:\Program Files\MySQL\*\bin\mysql.exe' -ErrorAction SilentlyContinue | Select-Object -First 1 -ExpandProperty FullName }
    if (-not $mysql) { throw 'Reset needs the mysql command-line client (it comes with MySQL Server) but it was not found.' }
    foreach ($port in 8081, 8082, 8083) {
        Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue |
            ForEach-Object { Stop-Process -Id $_.OwningProcess -Force -ErrorAction SilentlyContinue }
    }
    Start-Sleep -Seconds 3
    $env:MYSQL_PWD = $DbPassword
    & $mysql -h $DbHost -P $DbPort -u $DbUser -e 'DROP DATABASE IF EXISTS findloop_reports; DROP DATABASE IF EXISTS findloop_matching; DROP DATABASE IF EXISTS findloop_recovery;'
    Remove-Item Env:MYSQL_PWD
    if ($LASTEXITCODE -ne 0) { throw 'Could not reset the databases (wrong MySQL login?).' }
    Write-Host 'Reset: all ReturnTrail data deleted.'
}

$jdbcOptions = 'createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
New-Item -ItemType Directory -Force -Path (Join-Path $root 'logs') | Out-Null

function Start-App([string]$name, [int]$port, [string]$dir, [string]$command) {
    if (Test-Port $port) { Write-Host ("  {0,-9} already running on {1}" -f $name, $port); return }
    Write-Host ("  {0,-9} starting on {1}..." -f $name, $port)
    $log = Join-Path $root "logs\$name.log"
    # The new process inherits the environment variables set in this script.
    $inner = "`$Host.UI.RawUI.WindowTitle = 'ReturnTrail $name'; $command"
    if ($Hidden) {
        Start-Process -FilePath 'powershell' -WindowStyle Hidden -WorkingDirectory $dir `
            -ArgumentList '-NoProfile', '-Command', "$inner *> '$log'" | Out-Null
    } else {
        Start-Process -FilePath 'powershell' -WorkingDirectory $dir `
            -ArgumentList '-NoExit', '-NoProfile', '-Command', $inner | Out-Null
    }
}

function Wait-Port([string]$name, [int]$port, [int]$seconds) {
    for ($waited = 0; $waited -lt $seconds; $waited += 3) {
        if (Test-Port $port) { Write-Host ("  {0,-9} is up on {1}" -f $name, $port); return $true }
        Start-Sleep -Seconds 3
    }
    Write-Host ("  {0,-9} did NOT start within {1}s (see logs\{0}.log or its window)" -f $name, $seconds) -ForegroundColor Red
    return $false
}

Write-Host "`nStarting ReturnTrail (MySQL ${DbHost}:$DbPort as $DbUser)`n"

# ---------- the three Spring Boot services ----------
$env:REPORTS_DB_URL = "jdbc:mysql://${DbHost}:$DbPort/findloop_reports?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true&$jdbcOptions"
$env:REPORTS_DB_USERNAME = $DbUser
$env:REPORTS_DB_PASSWORD = $DbPassword
$env:SPRING_DATASOURCE_USERNAME = $DbUser
$env:SPRING_DATASOURCE_PASSWORD = $DbPassword

Start-App 'reports' 8081 (Join-Path $root 'services\reports') '.\mvnw.cmd spring-boot:run'

$env:SPRING_DATASOURCE_URL = "jdbc:mysql://${DbHost}:$DbPort/findloop_matching?$jdbcOptions"
Start-App 'matching' 8082 (Join-Path $root 'services\matching') '.\mvnw.cmd spring-boot:run'

$env:SPRING_DATASOURCE_URL = "jdbc:mysql://${DbHost}:$DbPort/findloop_recovery?$jdbcOptions"
Start-App 'recovery' 8083 (Join-Path $root 'services\recovery') '.\mvnw.cmd spring-boot:run'
Remove-Item Env:SPRING_DATASOURCE_URL -ErrorAction SilentlyContinue

# ---------- AI similarity service (optional) ----------
$aiOn = -not [string]::IsNullOrWhiteSpace($env:GEMINI_API_KEY) -and $env:GEMINI_API_KEY -ne 'PASTE_KEY_HERE'
if ($aiOn) {
    if (-not $env:GEMINI_EMBEDDING_MODEL)      { $env:GEMINI_EMBEDDING_MODEL = 'gemini-embedding-001' }
    if (-not $env:GEMINI_EMBEDDING_DIMENSIONS) { $env:GEMINI_EMBEDDING_DIMENSIONS = '768' }
    if (-not $env:SIMILARITY_FLOOR)            { $env:SIMILARITY_FLOOR = '0.78' }
    if (-not $env:SIMILARITY_CEILING)          { $env:SIMILARITY_CEILING = '0.92' }
    Start-App 'ai' 8084 $root '.\mvnw.cmd spring-boot:run'
} else {
    Write-Host '  ai        skipped (no GEMINI_API_KEY in .env): matching uses the plain rule score'
}

# ---------- website ----------
$frontend = Join-Path $root 'frontend'
if (-not (Test-Path (Join-Path $frontend 'node_modules'))) {
    Write-Host '  frontend  installing packages (first run only)...'
    Push-Location $frontend; npm install --no-audit --no-fund | Out-Null; Pop-Location
}
Start-App 'frontend' 5173 $frontend 'npm run dev'

# ---------- wait, then report ----------
Write-Host "`nWaiting for everything to come up (the first run downloads Maven packages and can take a few minutes)...`n"
$ok = $true
$ok = (Wait-Port 'reports'  8081 300) -and $ok
$ok = (Wait-Port 'matching' 8082 300) -and $ok
$ok = (Wait-Port 'recovery' 8083 300) -and $ok
if ($aiOn) { $ok = (Wait-Port 'ai' 8084 300) -and $ok }
$ok = (Wait-Port 'frontend' 5173 120) -and $ok

if ($Seed -and $ok) {
    Write-Host "`nCreating demo students and reports..."
    node (Join-Path $root 'scripts\demo-data.mjs') seed
}

if ($ok) {
    Write-Host "`nReady. Open http://localhost:5173/login.html" -ForegroundColor Green
    if ($Seed) { Write-Host 'Demo students: 10001 (finder), 10002 (owner), 10003 (other). The password is PASSWORD in scripts\demo-data.mjs.' }
    else { Write-Host 'No data yet: register a student, or run .\scripts\start-all.ps1 -Seed for demo students and reports.' }
    Write-Host 'Stop everything with .\scripts\stop-all.ps1'
} else {
    Write-Host "`nSomething did not start. Read the red lines above." -ForegroundColor Red
    exit 1
}
