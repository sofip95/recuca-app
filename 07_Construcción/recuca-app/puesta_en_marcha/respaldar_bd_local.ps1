# ---------------------------------------------------------------------------
# Respaldo de la base de datos LOCAL de desarrollo (no la de produccion)
#
# POR QUE EXISTE. Los dos guiones de 05_Infraestructura/Scripts_Respaldo
# (respaldo-bd.ps1 y respaldo-archivos.ps1) respaldan la base y el bucket de
# Railway, y ninguno de los dos existe todavia: el proyecto no se ha
# desplegado (DEC-154, main no recibe nada hasta cerrar los 8 modulos). Hasta
# ese dia, este guion es lo unico que protege el trabajo de digitar datos
# reales en la base local de Postgres.
#
# No sustituye a respaldo-bd.ps1 (DEC-043): no cifra, no tiene retencion
# abuelo-padre-hijo, y no sirve como archivo legal de veinte anios. Es solo
# una copia de seguridad de desarrollo, para no perder horas de digitacion
# por un tropiezo local.
#
#   Uso:  .\puesta_en_marcha\respaldar_bd_local.ps1
# ---------------------------------------------------------------------------
$ErrorActionPreference = "Stop"

$raiz    = Split-Path -Parent $PSScriptRoot
$archivo = Join-Path $raiz ".env"
$destino = Join-Path $raiz "Respaldos"   # ya esta en .gitignore (Respaldos/)

if (-not (Test-Path $archivo)) {
    Write-Host "No existe .env en $raiz" -ForegroundColor Red
    exit 1
}

# Mismo lector de .env que arrancar_backend.ps1, para no duplicar dos formas
# distintas de interpretar el archivo.
$valores = @{}
foreach ($linea in Get-Content $archivo) {
    $l = $linea.Trim()
    if ($l -eq "" -or $l.StartsWith("#")) { continue }

    $corte = $l.IndexOf("=")
    if ($corte -lt 1) { continue }

    $nombre = $l.Substring(0, $corte).Trim()
    $valor  = $l.Substring($corte + 1).Trim()
    if ($valor.Length -ge 2 -and $valor.StartsWith('"') -and $valor.EndsWith('"')) {
        $valor = $valor.Substring(1, $valor.Length - 2)
    }
    $valores[$nombre] = $valor
}

$obligatorias = @("RECUCA_BD_URL", "RECUCA_BD_MIGRACION_USUARIO", "RECUCA_BD_MIGRACION_CLAVE")
$faltan = $obligatorias | Where-Object { -not $valores.ContainsKey($_) -or [string]::IsNullOrWhiteSpace($valores[$_]) }
if ($faltan) {
    Write-Host "Faltan valores en .env: $($faltan -join ', ')" -ForegroundColor Red
    exit 1
}

# RECUCA_BD_URL es jdbc:postgresql://host:puerto/base — se usa el usuario de
# migracion (dueno del esquema) para que el volcado no tropiece con columnas
# que recuca_app no puede leer (DEC-055, tres roles de base de datos).
if ($valores["RECUCA_BD_URL"] -notmatch "jdbc:postgresql://([^:/]+):(\d+)/([^?]+)") {
    Write-Host "No se pudo interpretar RECUCA_BD_URL: $($valores['RECUCA_BD_URL'])" -ForegroundColor Red
    exit 1
}
$pgHost = $Matches[1]
$pgPuerto = $Matches[2]
$pgBase = $Matches[3]

$pgDump = "pg_dump"
if (-not (Get-Command $pgDump -ErrorAction SilentlyContinue)) {
    $candidato = "C:\Program Files\PostgreSQL\18\bin\pg_dump.exe"
    if (Test-Path $candidato) { $pgDump = $candidato }
    else {
        Write-Host "No se encuentra pg_dump ni en el PATH ni en $candidato" -ForegroundColor Red
        exit 1
    }
}
$pgRestore = $pgDump -replace "pg_dump", "pg_restore"

if (-not (Test-Path $destino)) { New-Item -ItemType Directory -Force -Path $destino | Out-Null }

$marca   = Get-Date -Format "yyyyMMdd-HHmmss"
$volcado = Join-Path $destino "recuca-local-$marca.dump"

Write-Host "Volcando '$pgBase' desde ${pgHost}:${pgPuerto} (usuario $($valores['RECUCA_BD_MIGRACION_USUARIO']))..." -ForegroundColor Cyan

$env:PGPASSWORD = $valores["RECUCA_BD_MIGRACION_CLAVE"]
try {
    & $pgDump --host=$pgHost --port=$pgPuerto --username=$($valores["RECUCA_BD_MIGRACION_USUARIO"]) `
        --dbname=$pgBase --format=custom --compress=9 --file=$volcado
    $codDump = $LASTEXITCODE

    if ($codDump -ne 0) {
        Remove-Item $volcado -Force -ErrorAction SilentlyContinue
        Write-Host "pg_dump devolvio codigo $codDump" -ForegroundColor Red
        exit $codDump
    }

    # Verificacion: si el indice del volcado no se puede listar, el archivo
    # esta corrupto o truncado, igual que valida respaldo-bd.ps1.
    & $pgRestore --list $volcado | Out-Null
    if ($LASTEXITCODE -ne 0) {
        # Sin esto (hallazgo de revision), un volcado corrupto que fallaba
        # solo en esta verificacion (pg_dump si habia terminado con codigo 0)
        # se quedaba en Respaldos/ indistinguible de uno bueno.
        Remove-Item $volcado -Force -ErrorAction SilentlyContinue
        Write-Host "El volcado no pasa la verificacion (pg_restore --list fallo)." -ForegroundColor Red
        exit 1
    }
}
finally {
    $env:PGPASSWORD = $null
}

$bytes = (Get-Item $volcado).Length
Write-Host ("Respaldo correcto: {0} ({1:N2} MB)" -f (Split-Path $volcado -Leaf), ($bytes / 1MB)) -ForegroundColor Green
Write-Host "Carpeta: $destino" -ForegroundColor Green
