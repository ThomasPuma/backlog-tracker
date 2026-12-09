$ErrorActionPreference = "Continue"
Set-Location $PSScriptRoot

function Buscar-Psql {
    $cmd = Get-Command psql -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    foreach ($base in @("C:\Program Files\PostgreSQL", "D:\Program Files\PostgreSQL", "D:\Archivos de Programa\PostgreSQL")) {
        if (Test-Path $base) {
            $encontrado = Get-ChildItem -Path $base -Directory -ErrorAction SilentlyContinue |
                Sort-Object Name -Descending |
                ForEach-Object { Join-Path $_.FullName "bin\psql.exe" } |
                Where-Object { Test-Path $_ } |
                Select-Object -First 1
            if ($encontrado) { return $encontrado }
        }
    }
    return $null
}

$psql = Buscar-Psql
if (-not $psql) {
    Write-Host "No se encontro psql.exe en este notebook." -ForegroundColor Red
    Read-Host "Presiona Enter para cerrar"
    exit 1
}

$pgPass = Read-Host "Ingresa la clave del usuario 'postgres' (Enter para usar 'admin')"
if ([string]::IsNullOrWhiteSpace($pgPass)) { $pgPass = "admin" }
$env:PGPASSWORD = $pgPass

Write-Host "Cargando tus 15 obras reales en backlog_tracker_db..." -ForegroundColor Cyan
& $psql -U postgres -h localhost -d backlog_tracker_db -f (Join-Path $PSScriptRoot "database\respaldo_datos.sql")

if ($LASTEXITCODE -eq 0) {
    Write-Host "`nListo! Recarga http://localhost:4200 en tu navegador." -ForegroundColor Green
} else {
    Write-Host "`nHubo un problema al restaurar los datos." -ForegroundColor Red
}

Read-Host "`nPresiona Enter para cerrar"
