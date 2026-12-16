# Starts the AI similarity service on port 8084.
# Reads GEMINI_API_KEY from the git-ignored .env file in the repository root, so the key is never typed
# into a command or committed. Run from anywhere:  .\scripts\start-ai.ps1
$root = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $root '.env'

if (-not (Test-Path $envFile)) { Write-Error "No .env file at $envFile. Create it with a line GEMINI_API_KEY=your-key"; exit 1 }

# Load KEY=VALUE lines from .env (ignores blank lines and # comments)
foreach ($line in Get-Content $envFile) {
    if ($line -match '^\s*#' -or $line -notmatch '=') { continue }
    $name, $value = $line -split '=', 2
    Set-Item -Path "Env:$($name.Trim())" -Value $value.Trim().Trim('"').Trim("'")
}

$key = $env:GEMINI_API_KEY
if ([string]::IsNullOrWhiteSpace($key) -or $key -eq 'PASTE_KEY_HERE') {
    Write-Error 'GEMINI_API_KEY in .env is empty or still the placeholder.'; exit 1
}
Write-Host "Gemini key loaded (length $($key.Length))."   # length only, never the key itself

# Settings with sensible defaults; .env can override any of them
if (-not $env:GEMINI_EMBEDDING_MODEL)      { $env:GEMINI_EMBEDDING_MODEL = 'gemini-embedding-001' }
if (-not $env:GEMINI_EMBEDDING_DIMENSIONS) { $env:GEMINI_EMBEDDING_DIMENSIONS = '768' }
if (-not $env:INTERNAL_SERVICE_TOKEN)      { $env:INTERNAL_SERVICE_TOKEN = 'demo-internal-token' }  # must equal the other services'
# Calibrated 16 Dec 2026 with real gemini-embedding-001 scores: true matches ~0.90-0.92, related items
# ~0.80-0.85, unrelated ~0.77-0.78. (The README's 0.25/0.80 scored a calculator against earbuds as 100.)
if (-not $env:SIMILARITY_FLOOR)            { $env:SIMILARITY_FLOOR = '0.78' }
if (-not $env:SIMILARITY_CEILING)          { $env:SIMILARITY_CEILING = '0.92' }

Set-Location $root
& .\mvnw.cmd spring-boot:run
