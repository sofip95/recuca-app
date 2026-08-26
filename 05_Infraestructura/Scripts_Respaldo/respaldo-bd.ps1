#Requires -Version 5.1
<#
    respaldo-bd.ps1  —  Recuca (SG de SST y RRHH)

    Respaldo diario de PostgreSQL: volcado, verificacion, cifrado y rotacion
    abuelo-padre-hijo.

    Implementa DEC-043. La serie anual sin limite es lo que satisface la
    retencion de 20 anios del Decreto 1072 de 2015, art. 2.2.4.6.13.

    ------------------------------------------------------------------
    ANTES DE USARLO, una sola vez
    ------------------------------------------------------------------

      1) Guardar la credencial de la base. Queda cifrada con DPAPI: solo
         puede descifrarla SU usuario de Windows EN ESTE equipo.

         New-Item -ItemType Directory -Force "$env:APPDATA\Recuca" | Out-Null
         Get-Credential -UserName "postgres" -Message "Password de PostgreSQL" |
             Export-CliXml "$env:APPDATA\Recuca\db.cred"

      2) Guardar la contrasenia de cifrado de los archivos:

         Get-Credential -UserName "cifrado" -Message "Contrasenia de cifrado" |
             Export-CliXml "$env:APPDATA\Recuca\cifrado.cred"

         >>> ESA CONTRASENIA VA TAMBIEN EN UN GESTOR DE CONTRASENIAS. <<<
         Si solo vive en este PC y el PC se dania, los respaldos son
         inservibles. Un respaldo cifrado con una contrasenia perdida
         equivale a no tener respaldo.

      3) Ajustar la seccion CONFIGURACION.

      4) Ejecutarlo A MANO y comprobar que termina con codigo 0.
         Solo despues programarlo en el Programador de tareas.
#>

$ErrorActionPreference = 'Stop'

# =========================  CONFIGURACION  ==========================
# Los valores de conexion salen de DATABASE_PUBLIC_URL en Railway:
# panel > servicio Postgres > pestania Variables.
# Formato:  postgresql://USUARIO:CLAVE@HOST:PUERTO/BASE
# OJO: DATABASE_URL (sin PUBLIC) es la red interna y NO funciona desde aqui.

$Cfg = @{
    PgHost              = 'CAMBIAR.proxy.rlwy.net'
    PgPuerto            = '00000'
    PgBase              = 'railway'
    PgUsuario           = 'postgres'

    Raiz                = 'D:\RespaldosRecuca'      # unidad con BitLocker activo
    PgBin               = 'C:\Program Files\PostgreSQL\18\bin'
    SieteZip            = 'C:\Program Files\7-Zip\7z.exe'

    CredBd              = "$env:APPDATA\Recuca\db.cred"
    CredCifrado         = "$env:APPDATA\Recuca\cifrado.cred"

    DiariosAConservar   = 14
    MensualesAConservar = 24
    # Los anuales NO se purgan nunca. Son el archivo legal.

    TamanioMinimoBytes  = 51200    # 50 KB. Por debajo, algo salio mal.
}
# ====================================================================

$marca = Get-Date -Format 'yyyyMMdd-HHmmss'
$hoy   = Get-Date

$Dir = @{
    diario  = Join-Path $Cfg.Raiz 'diario'
    mensual = Join-Path $Cfg.Raiz 'mensual'
    anual   = Join-Path $Cfg.Raiz 'anual'
    trabajo = Join-Path $Cfg.Raiz 'temp'
    log     = Join-Path $Cfg.Raiz 'bitacora'
}
foreach ($c in $Dir.Values) {
    if (-not (Test-Path $c)) { New-Item -ItemType Directory -Force -Path $c | Out-Null }
}

$Log    = Join-Path $Dir.log ('respaldo-{0}.log' -f (Get-Date -Format 'yyyy-MM'))
$Estado = Join-Path $Cfg.Raiz 'ESTADO.txt'

function Escribir {
    param([string]$Texto, [string]$Nivel = 'INFO')
    $linea = '{0}  [{1}]  {2}' -f (Get-Date -Format 'yyyy-MM-dd HH:mm:ss'), $Nivel, $Texto
    Add-Content -Path $Log -Value $linea -Encoding UTF8
    Write-Host $linea
}

# Los programas externos (pg_dump, 7z) escriben avisos en stderr. Con
# ErrorActionPreference = Stop eso puede abortar el script aunque el
# programa haya terminado bien. Esta funcion los aisla y devuelve el
# codigo de salida real.
function Ejecutar {
    param([string]$Programa, [string[]]$Argumentos, [string]$Etiqueta = 'cmd')
    $previo = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        & $Programa @Argumentos 2>&1 | ForEach-Object { Escribir ([string]$_) $Etiqueta }
        return $LASTEXITCODE
    }
    finally { $ErrorActionPreference = $previo }
}

function Terminar {
    param([string]$Texto, [int]$Codigo)
    $env:PGPASSWORD = $null
    $resultado = if ($Codigo -eq 0) { 'CORRECTO' } else { 'FALLO' }
    $contenido = @"
Ultimo respaldo : $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')
Resultado       : $resultado
Detalle         : $Texto
Bitacora        : $Log
"@
    Set-Content -Path $Estado -Value $contenido -Encoding UTF8
    if ($Codigo -eq 0) { Escribir $Texto 'OK' } else { Escribir $Texto 'ERROR' }
    exit $Codigo
}

Escribir '===== Inicio del respaldo ====='

# ---------- 1. Comprobaciones previas ----------
$PgDump    = Join-Path $Cfg.PgBin 'pg_dump.exe'
$PgRestore = Join-Path $Cfg.PgBin 'pg_restore.exe'
$Zip       = $Cfg.SieteZip

foreach ($ruta in @($PgDump, $PgRestore, $Zip)) {
    if (-not (Test-Path $ruta)) { Terminar "No se encuentra: $ruta" 1 }
}
foreach ($ruta in @($Cfg.CredBd, $Cfg.CredCifrado)) {
    if (-not (Test-Path $ruta)) { Terminar "Falta la credencial: $ruta  (ver cabecera del script)" 1 }
}

# ---------- 2. Credenciales ----------
try {
    $credBd      = Import-CliXml -Path $Cfg.CredBd
    $credCifrado = Import-CliXml -Path $Cfg.CredCifrado
}
catch {
    Terminar "No se pudieron descifrar las credenciales. Se crearon con otro usuario de Windows o en otro equipo. Detalle: $($_.Exception.Message)" 1
}
$env:PGPASSWORD = $credBd.GetNetworkCredential().Password
$clave = $credCifrado.GetNetworkCredential().Password

# ---------- 3. Volcado ----------
$volcado = Join-Path $Dir.trabajo "recuca-$marca.dump"
Escribir "Volcando '$($Cfg.PgBase)' desde $($Cfg.PgHost)..."

$argsDump = @(
    "--host=$($Cfg.PgHost)"
    "--port=$($Cfg.PgPuerto)"
    "--username=$($Cfg.PgUsuario)"
    "--dbname=$($Cfg.PgBase)"
    '--format=custom'
    '--compress=9'
    '--no-owner'
    '--no-privileges'
    "--file=$volcado"
)
$cod = Ejecutar -Programa $PgDump -Argumentos $argsDump -Etiqueta 'pg_dump'
if ($cod -ne 0) {
    Remove-Item $volcado -Force -ErrorAction SilentlyContinue
    Terminar "pg_dump devolvio codigo $cod" 2
}

# ---------- 4. Verificacion nivel 1: el archivo es legible ----------
Escribir 'Verificando el indice del volcado...'
$cod = Ejecutar -Programa $PgRestore -Argumentos @('--list', $volcado) -Etiqueta 'pg_restore'
if ($cod -ne 0) {
    Remove-Item $volcado -Force -ErrorAction SilentlyContinue
    Terminar 'El volcado esta corrupto o truncado: pg_restore --list fallo' 3
}

# ---------- 5. Verificacion nivel 2: el tamanio es razonable ----------
$bytes = (Get-Item $volcado).Length
Escribir ('Tamanio del volcado: {0:N2} MB' -f ($bytes / 1MB))

if ($bytes -lt $Cfg.TamanioMinimoBytes) {
    Remove-Item $volcado -Force -ErrorAction SilentlyContinue
    Terminar "El volcado pesa $bytes bytes, por debajo del minimo configurado. Probable base vacia o conexion equivocada." 4
}

$previos = @(Get-ChildItem -Path (Join-Path $Dir.diario '*.7z') -ErrorAction SilentlyContinue |
             Sort-Object LastWriteTime -Descending)
if ($previos.Count -gt 0 -and $bytes -lt ($previos[0].Length * 0.5)) {
    Escribir "AVISO: el volcado pesa menos de la mitad que el anterior ($($previos[0].Name)). Conviene revisarlo." 'AVISO'
}

# ---------- 6. Cifrado ----------
# El volcado ya viene comprimido por pg_dump, asi que 7-Zip solo cifra
# (-mx=0, sin recomprimir). -mhe=on cifra tambien los nombres de archivo.
$cifrado = Join-Path $Dir.diario "recuca-$marca.7z"
Escribir 'Cifrando con AES-256...'

$cod = Ejecutar -Programa $Zip -Argumentos @('a', '-t7z', "-p$clave", '-mhe=on', '-mx=0', $cifrado, $volcado) -Etiqueta '7zip'
$clave = $null
Remove-Item $volcado -Force -ErrorAction SilentlyContinue   # el volcado en claro nunca se conserva

if ($cod -ne 0) { Terminar "7-Zip devolvio codigo $cod" 5 }
if (-not (Test-Path $cifrado)) { Terminar 'El archivo cifrado no se creo.' 5 }

Escribir ('Cifrado correcto: {0} ({1:N2} MB)' -f (Split-Path $cifrado -Leaf), ((Get-Item $cifrado).Length / 1MB))

# ---------- 7. Rotacion abuelo-padre-hijo ----------
if ($hoy.Day -eq 1) {
    Copy-Item -Path $cifrado -Destination (Join-Path $Dir.mensual (Split-Path $cifrado -Leaf)) -Force
    Escribir 'Copia mensual creada.'
    if ($hoy.Month -eq 1) {
        Copy-Item -Path $cifrado -Destination (Join-Path $Dir.anual (Split-Path $cifrado -Leaf)) -Force
        Escribir 'Copia ANUAL creada (retencion indefinida, Decreto 1072).'
    }
}

function Purgar {
    param([string]$Carpeta, [int]$Conservar, [string]$Etiqueta)
    $sobran = @(Get-ChildItem -Path (Join-Path $Carpeta '*.7z') -ErrorAction SilentlyContinue |
                Sort-Object LastWriteTime -Descending | Select-Object -Skip $Conservar)
    foreach ($f in $sobran) {
        Remove-Item -Path $f.FullName -Force
        Escribir "Purgado ($Etiqueta): $($f.Name)"
    }
}
Purgar -Carpeta $Dir.diario  -Conservar $Cfg.DiariosAConservar   -Etiqueta 'diario'
Purgar -Carpeta $Dir.mensual -Conservar $Cfg.MensualesAConservar -Etiqueta 'mensual'
# La serie anual NO se purga.

# ---------- 8. Resumen ----------
$nD = @(Get-ChildItem -Path (Join-Path $Dir.diario  '*.7z') -ErrorAction SilentlyContinue).Count
$nM = @(Get-ChildItem -Path (Join-Path $Dir.mensual '*.7z') -ErrorAction SilentlyContinue).Count
$nA = @(Get-ChildItem -Path (Join-Path $Dir.anual   '*.7z') -ErrorAction SilentlyContinue).Count
Escribir "Archivo actual: $nD diarios, $nM mensuales, $nA anuales."

Terminar 'Respaldo completado sin errores.' 0
