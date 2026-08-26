#Requires -Version 5.1
<#
    verificar-restauracion.ps1  —  Recuca (SG de SST y RRHH)

    Ensayo MENSUAL de restauracion. Restaura el ultimo respaldo en una base
    LOCAL temporal y comprueba que los datos esten completos y frescos.

    Un respaldo que nunca se ha restaurado no es un respaldo: es una
    suposicion. El modo de fallo tipico no es que el archivo se corrompa,
    sino que la tarea lleve meses volcando algo equivocado sin que nadie
    lo note. El paso de frescura (seccion 5) es el que detecta eso.

    NUNCA TOCA PRODUCCION. Trabaja contra el PostgreSQL de este PC.

    ------------------------------------------------------------------
    REQUISITOS
    ------------------------------------------------------------------
      - PostgreSQL 18 instalado localmente (el servidor, no solo las
        herramientas de linea de comandos).
      - Credencial del PostgreSQL local:

            Get-Credential -UserName "postgres" -Message "PostgreSQL LOCAL" |
                Export-CliXml "$env:APPDATA\Recuca\local.cred"

      - Credencial de cifrado, ya creada para respaldo-bd.ps1.

    ------------------------------------------------------------------
    USO
    ------------------------------------------------------------------
      .\verificar-restauracion.ps1
      .\verificar-restauracion.ps1 -Archivo "D:\RespaldosRecuca\anual\recuca-20260101-020000.7z"
      .\verificar-restauracion.ps1 -ConservarBase     # para inspeccionarla luego
#>

param(
    [string]$Archivo,
    [switch]$ConservarBase
)

$ErrorActionPreference = 'Stop'

# =========================  CONFIGURACION  ==========================
$Cfg = @{
    Raiz        = 'D:\RespaldosRecuca'
    PgBin       = 'C:\Program Files\PostgreSQL\18\bin'
    SieteZip    = 'C:\Program Files\7-Zip\7z.exe'
    CredLocal   = "$env:APPDATA\Recuca\local.cred"
    CredCifrado = "$env:APPDATA\Recuca\cifrado.cred"
    HostLocal   = 'localhost'
    PuertoLocal = '5432'
    BaseEnsayo  = 'recuca_verificacion'

    # Tablas cuyo conteo exacto interesa. Ajustar a los nombres del MER.
    TablasClave = @('empleado', 'contrato', 'registro_auditoria')

    # Tabla y columna que delatan un respaldo congelado.
    TablaFrescura   = 'registro_auditoria'
    ColumnaFrescura = 'fecha_hora'
    DiasTolerancia  = 3

    # El MER define 79 tablas. Por debajo de este umbral, algo falta.
    TablasMinimas   = 50
}
# ====================================================================

$PgRestore = Join-Path $Cfg.PgBin 'pg_restore.exe'
$Psql      = Join-Path $Cfg.PgBin 'psql.exe'
$Zip       = $Cfg.SieteZip
$Temp      = Join-Path $Cfg.Raiz 'temp-verificacion'
$Problemas = New-Object System.Collections.ArrayList

function Escribir { param([string]$T, [string]$N = 'INFO')
    Write-Host ('{0}  [{1}]  {2}' -f (Get-Date -Format 'HH:mm:ss'), $N, $T)
}
function Anotar { param([string]$T)
    [void]$Problemas.Add($T); Escribir $T 'FALLO'
}
function Ejecutar {
    param([string]$Programa, [string[]]$Argumentos, [switch]$Silencioso)
    $previo = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        if ($Silencioso) { & $Programa @Argumentos 2>&1 | Out-Null }
        else             { & $Programa @Argumentos 2>&1 | ForEach-Object { Escribir ([string]$_) 'cmd' } }
        return $LASTEXITCODE
    }
    finally { $ErrorActionPreference = $previo }
}
function Consultar { param([string]$Sql)
    $previo = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        $r = & $Psql "--host=$($Cfg.HostLocal)" "--port=$($Cfg.PuertoLocal)" `
                     '--username=postgres' "--dbname=$($Cfg.BaseEnsayo)" `
                     '--tuples-only' '--no-align' "--command=$Sql" 2>$null
        return ([string]($r -join '')).Trim()
    }
    finally { $ErrorActionPreference = $previo }
}

Escribir '===== Ensayo de restauracion ====='

foreach ($ruta in @($PgRestore, $Psql, $Zip, $Cfg.CredLocal, $Cfg.CredCifrado)) {
    if (-not (Test-Path $ruta)) { Escribir "No se encuentra: $ruta" 'ERROR'; exit 1 }
}

# ---------- 1. Elegir el respaldo ----------
if (-not $Archivo) {
    $cand = @(Get-ChildItem -Path (Join-Path $Cfg.Raiz 'diario\*.7z') -ErrorAction SilentlyContinue |
              Sort-Object LastWriteTime -Descending)
    if ($cand.Count -gt 0) { $Archivo = $cand[0].FullName }
}
if (-not $Archivo -or -not (Test-Path $Archivo)) {
    Escribir 'No se encontro ningun respaldo para verificar.' 'ERROR'; exit 1
}

$horas = [math]::Round(((Get-Date) - (Get-Item $Archivo).LastWriteTime).TotalHours, 1)
Escribir "Respaldo: $(Split-Path $Archivo -Leaf)  ($horas horas de antiguedad)"
if ($horas -gt 48) {
    Anotar "El respaldo mas reciente tiene mas de 48 horas. La tarea programada podria no estar ejecutandose."
}

# ---------- 2. Descifrar ----------
if (Test-Path $Temp) { Remove-Item $Temp -Recurse -Force }
New-Item -ItemType Directory -Force -Path $Temp | Out-Null

$clave = (Import-CliXml -Path $Cfg.CredCifrado).GetNetworkCredential().Password
Escribir 'Descifrando...'
$cod = Ejecutar -Programa $Zip -Argumentos @('x', "-p$clave", "-o$Temp", $Archivo, '-y') -Silencioso
$clave = $null
if ($cod -ne 0) {
    Remove-Item $Temp -Recurse -Force -ErrorAction SilentlyContinue
    Escribir "7-Zip fallo (codigo $cod). Contrasenia incorrecta o archivo danado." 'ERROR'; exit 2
}

$dumps = @(Get-ChildItem -Path (Join-Path $Temp '*.dump') -ErrorAction SilentlyContinue)
if ($dumps.Count -eq 0) {
    Remove-Item $Temp -Recurse -Force -ErrorAction SilentlyContinue
    Escribir 'El archivo cifrado no contiene ningun .dump.' 'ERROR'; exit 2
}
$volcado = $dumps[0].FullName

# ---------- 3. Base temporal ----------
$env:PGPASSWORD = (Import-CliXml -Path $Cfg.CredLocal).GetNetworkCredential().Password

Escribir "Creando base temporal '$($Cfg.BaseEnsayo)'..."
$comunes = @("--host=$($Cfg.HostLocal)", "--port=$($Cfg.PuertoLocal)", '--username=postgres', '--dbname=postgres')
Ejecutar -Programa $Psql -Argumentos ($comunes + "--command=DROP DATABASE IF EXISTS $($Cfg.BaseEnsayo);") -Silencioso | Out-Null
$cod = Ejecutar -Programa $Psql -Argumentos ($comunes + "--command=CREATE DATABASE $($Cfg.BaseEnsayo);") -Silencioso
if ($cod -ne 0) {
    Remove-Item $Temp -Recurse -Force -ErrorAction SilentlyContinue
    $env:PGPASSWORD = $null
    Escribir 'No se pudo crear la base temporal. Verifique que el PostgreSQL local este en marcha.' 'ERROR'; exit 3
}

# ---------- 4. Restaurar ----------
Escribir 'Restaurando (puede tardar varios minutos)...'
$inicio = Get-Date
Ejecutar -Programa $PgRestore -Argumentos @(
    "--host=$($Cfg.HostLocal)", "--port=$($Cfg.PuertoLocal)", '--username=postgres'
    "--dbname=$($Cfg.BaseEnsayo)", '--no-owner', '--no-privileges', '--jobs=4', $volcado
) -Silencioso | Out-Null
Escribir ('Restauracion terminada en {0} minutos.' -f [math]::Round(((Get-Date) - $inicio).TotalMinutes, 1))

Remove-Item $Temp -Recurse -Force -ErrorAction SilentlyContinue   # el volcado en claro no sobrevive al ensayo

# ---------- 5. Comprobaciones ----------
Escribir ''
Escribir '--- Comprobaciones ---'

$nTablas = 0
[int]::TryParse((Consultar "SELECT count(*) FROM information_schema.tables WHERE table_schema='public';"), [ref]$nTablas) | Out-Null
Escribir "Tablas restauradas: $nTablas"
if ($nTablas -lt $Cfg.TablasMinimas) {
    Anotar "Solo $nTablas tablas. El MER define 79; el respaldo parece incompleto."
}

foreach ($t in $Cfg.TablasClave) {
    if ((Consultar "SELECT to_regclass('public.$t') IS NOT NULL;") -ne 't') {
        Anotar "No existe la tabla $t."
        continue
    }
    $n = 0
    [int]::TryParse((Consultar "SELECT count(*) FROM $t;"), [ref]$n) | Out-Null
    Escribir ('  {0,-24} {1,10:N0} filas' -f $t, $n)
    if ($n -eq 0) { Anotar "La tabla $t esta vacia." }
}

# Frescura: el fallo silencioso mas peligroso
$tf = $Cfg.TablaFrescura
if ((Consultar "SELECT to_regclass('public.$tf') IS NOT NULL;") -eq 't') {
    $ultima = Consultar "SELECT to_char(max($($Cfg.ColumnaFrescura)), 'YYYY-MM-DD HH24:MI:SS') FROM $tf;"
    if ($ultima) {
        $fecha = [datetime]::ParseExact($ultima, 'yyyy-MM-dd HH:mm:ss', [Globalization.CultureInfo]::InvariantCulture)
        $dias  = [math]::Round(((Get-Date) - $fecha).TotalDays, 1)
        Escribir "Ultimo registro de auditoria: $ultima  (hace $dias dias)"
        if ($dias -gt $Cfg.DiasTolerancia) {
            Anotar "El dato mas reciente tiene $dias dias. El respaldo se restaura bien, pero su contenido esta congelado."
        }
    }
    else { Anotar "No hay registros en $tf." }
}

$fks = 0
[int]::TryParse((Consultar "SELECT count(*) FROM information_schema.table_constraints WHERE constraint_type='FOREIGN KEY' AND table_schema='public';"), [ref]$fks) | Out-Null
Escribir "Claves foraneas presentes: $fks"
if ($fks -eq 0) { Anotar 'No se restauro ninguna clave foranea.' }

# ---------- 6. Limpieza y veredicto ----------
if (-not $ConservarBase) {
    Ejecutar -Programa $Psql -Argumentos ($comunes + "--command=DROP DATABASE IF EXISTS $($Cfg.BaseEnsayo);") -Silencioso | Out-Null
    Escribir 'Base temporal eliminada.'
}
else { Escribir "Base temporal conservada: $($Cfg.BaseEnsayo)" 'AVISO' }
$env:PGPASSWORD = $null

$registro = Join-Path $Cfg.Raiz 'ENSAYOS-DE-RESTAURACION.txt'
$nombre   = Split-Path $Archivo -Leaf
Escribir ''

if ($Problemas.Count -eq 0) {
    Escribir '===== VERIFICACION CORRECTA =====' 'OK'
    Add-Content -Path $registro -Encoding UTF8 -Value "$(Get-Date -Format 'yyyy-MM-dd')  CORRECTO  $nombre  $nTablas tablas"
    exit 0
}
else {
    Escribir "===== SE ENCONTRARON $($Problemas.Count) PROBLEMAS =====" 'ERROR'
    foreach ($p in $Problemas) { Escribir "  - $p" 'ERROR' }
    Add-Content -Path $registro -Encoding UTF8 -Value "$(Get-Date -Format 'yyyy-MM-dd')  FALLO  $nombre  $($Problemas -join ' | ')"
    exit 4
}
