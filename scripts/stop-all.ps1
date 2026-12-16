# Stops everything start-all.ps1 started: the three services, the AI service and the website.
foreach ($entry in @(@('reports', 8081), @('matching', 8082), @('recovery', 8083), @('ai', 8084), @('frontend', 5173))) {
    $name, $port = $entry
    $connections = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
    if (-not $connections) { Write-Host ("  {0,-9} not running" -f $name); continue }
    $connections | Select-Object -ExpandProperty OwningProcess -Unique | ForEach-Object {
        Stop-Process -Id $_ -Force -ErrorAction SilentlyContinue
        Write-Host ("  {0,-9} stopped (port {1})" -f $name, $port)
    }
}
