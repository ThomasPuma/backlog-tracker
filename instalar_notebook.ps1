$ErrorActionPreference = "Continue"
Set-Location $PSScriptRoot

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "   INSTALADOR DE BACKLOG TRACKER PARA NOTEBOOK" -ForegroundColor Cyan
Write-Host "   (Java 21 + Spring Boot + PostgreSQL + Angular 18)" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host ""

function Refrescar-Path {
    $machine = [Environment]::GetEnvironmentVariable("Path", "Machine")
    $user = [Environment]::GetEnvironmentVariable("Path", "User")
    $env:Path = "$machine;$user"
}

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

try {
    # ------------------------------------------------------------------
    # 1. Verificar Java (JDK 21+)
    # ------------------------------------------------------------------
    Write-Host "[1/5] Verificando Java (JDK 21+)..." -ForegroundColor Yellow
    $javaCmd = Get-Command java -ErrorAction SilentlyContinue
    if (-not $javaCmd) {
        Write-Host "  Java no esta instalado en este notebook." -ForegroundColor Red
        $resp = Read-Host "  Quieres instalar Java 21 (Temurin) automaticamente con winget? (S/N)"
        if ($resp -match "^[sS]") {
            winget install --id EclipseAdoptium.Temurin.21.JDK -e --accept-package-agreements --accept-source-agreements
            Refrescar-Path
        } else {
            Write-Host "  Instala JDK 21 desde https://adoptium.net y vuelve a ejecutar este script." -ForegroundColor Red
            exit 1
        }
    } else {
        $verJava = cmd /c "java -version 2>&1" | Select-Object -First 1
        Write-Host "  OK: $verJava" -ForegroundColor Green
    }

    # ------------------------------------------------------------------
    # 2. Verificar Node.js y npm
    # ------------------------------------------------------------------
    Write-Host "`n[2/5] Verificando Node.js y npm..." -ForegroundColor Yellow
    $nodeCmd = Get-Command node -ErrorAction SilentlyContinue
    if (-not $nodeCmd) {
        Write-Host "  Node.js no esta instalado en este notebook." -ForegroundColor Red
        $resp = Read-Host "  Quieres instalar Node.js LTS automaticamente con winget? (S/N)"
        if ($resp -match "^[sS]") {
            winget install --id OpenJS.NodeJS.LTS -e --accept-package-agreements --accept-source-agreements
            Refrescar-Path
        } else {
            Write-Host "  Instala Node.js LTS desde https://nodejs.org y vuelve a ejecutar este script." -ForegroundColor Red
            exit 1
        }
    } else {
        $verNode = cmd /c "node -v 2>&1"
        Write-Host "  OK: Node $verNode" -ForegroundColor Green
    }

    # ------------------------------------------------------------------
    # 3. Verificar PostgreSQL y crear la base de datos
    # ------------------------------------------------------------------
    Write-Host "`n[3/5] Verificando PostgreSQL y creando backlog_tracker_db..." -ForegroundColor Yellow
    $psql = Buscar-Psql
    if (-not $psql) {
        Write-Host "  No se encontro PostgreSQL instalado en este notebook." -ForegroundColor Red
        Write-Host "  Descargalo desde https://www.postgresql.org/download/windows/ (ponle clave 'admin' al usuario postgres)" -ForegroundColor Yellow
        Write-Host "  y luego vuelve a ejecutar INSTALAR_EN_NOTEBOOK.bat." -ForegroundColor Yellow
        Write-Host "  Continuando con Backend y Frontend..." -ForegroundColor Yellow
    } else {
        Write-Host "  OK: $psql" -ForegroundColor Green

        $pgSvc = Get-Service -Name "*postgres*" -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($pgSvc -and $pgSvc.Status -ne "Running") {
            Write-Host "  Aviso: el servicio $($pgSvc.Name) esta detenido. Intentando iniciarlo..." -ForegroundColor Yellow
            Start-Service $pgSvc.Name -ErrorAction SilentlyContinue
        }

        $pgPass = Read-Host "  Ingresa la clave del usuario 'postgres' de este notebook (Enter para usar 'admin')"
        if ([string]::IsNullOrWhiteSpace($pgPass)) { $pgPass = "admin" }

        $env:PGPASSWORD = $pgPass
        $exists = & $psql -U postgres -h localhost -tAc "SELECT 1 FROM pg_database WHERE datname='backlog_tracker_db'" 2>&1
        if ($LASTEXITCODE -ne 0) {
            Write-Host "  No se pudo conectar a PostgreSQL con esa clave: $exists" -ForegroundColor Red
            Write-Host "  Verifica la clave o que el servicio PostgreSQL este iniciado y vuelve a correr este script." -ForegroundColor Yellow
        } else {
            if ("$exists".Trim() -ne "1") {
                Write-Host "  Creando base de datos backlog_tracker_db..." -ForegroundColor Cyan
                & $psql -U postgres -h localhost -c "CREATE DATABASE backlog_tracker_db;" | Out-Null
            } else {
                Write-Host "  La base de datos backlog_tracker_db ya existe." -ForegroundColor Green
            }

            Write-Host "  Aplicando database\schema.sql y database\seed.sql..." -ForegroundColor Cyan
            & $psql -U postgres -h localhost -d backlog_tracker_db -f (Join-Path $PSScriptRoot "database\schema.sql") | Out-Null
            & $psql -U postgres -h localhost -d backlog_tracker_db -f (Join-Path $PSScriptRoot "database\seed.sql") | Out-Null
            Write-Host "  OK: Base de datos lista con tablas y datos iniciales." -ForegroundColor Green

            $envFile = Join-Path $PSScriptRoot "backend\.env.properties"
            if (-not (Test-Path $envFile)) {
                Set-Content -Path $envFile -Value "# Secretos locales (ignorado por Git)`nDB_PASSWORD=$pgPass`nRAWG_API_KEY=" -Encoding UTF8
            } elseif ($pgPass -ne "admin") {
                $contenido = Get-Content -Path $envFile -Raw -Encoding UTF8
                if ($contenido -match "(?m)^DB_PASSWORD=") {
                    $contenido = $contenido -replace "(?m)^DB_PASSWORD=.*$", "DB_PASSWORD=$pgPass"
                } else {
                    $contenido = $contenido.TrimEnd() + "`nDB_PASSWORD=$pgPass`n"
                }
                Set-Content -Path $envFile -Value $contenido -Encoding UTF8
            }
        }
    }

    # ------------------------------------------------------------------
    # 4. Instalar dependencias y compilar Backend (Spring Boot / Maven)
    # ------------------------------------------------------------------
    Write-Host "`n[4/5] Descargando dependencias y compilando Backend (Spring Boot)..." -ForegroundColor Yellow
    Push-Location (Join-Path $PSScriptRoot "backend")
    try {
        & .\mvnw.cmd compile
        if ($LASTEXITCODE -ne 0) {
            Write-Host "  Error compilando el backend con Maven (codigo $LASTEXITCODE)." -ForegroundColor Red
        } else {
            Write-Host "  OK: Backend Spring Boot compilado." -ForegroundColor Green
        }
    } finally {
        Pop-Location
    }

    # ------------------------------------------------------------------
    # 5. Instalar dependencias del Frontend (Angular / npm)
    # ------------------------------------------------------------------
    Write-Host "`n[5/5] Instalando dependencias del Frontend (Angular npm install)..." -ForegroundColor Yellow
    Push-Location (Join-Path $PSScriptRoot "frontend")
    try {
        & npm install
        if ($LASTEXITCODE -ne 0) {
            Write-Host "  Error ejecutando npm install en frontend (codigo $LASTEXITCODE)." -ForegroundColor Red
        } else {
            Write-Host "  OK: Dependencias de Angular instaladas." -ForegroundColor Green
        }
    } finally {
        Pop-Location
    }

    Write-Host "`n==========================================================" -ForegroundColor Green
    Write-Host "  PROCESO TERMINADO." -ForegroundColor Green
    Write-Host "  Para abrir la web, haz doble clic en: INICIAR_APP.bat" -ForegroundColor Green
    Write-Host "==========================================================" -ForegroundColor Green
} catch {
    Write-Host "`nError inesperado: $($_.Exception.Message)" -ForegroundColor Red
} finally {
    Read-Host "`nPresiona Enter para cerrar esta ventana"
}
