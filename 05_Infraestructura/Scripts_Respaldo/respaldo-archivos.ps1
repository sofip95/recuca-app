#Requires -Version 5.1
<#
    respaldo-archivos.ps1  —  Recuca (SG de SST y RRHH)

    Copia semanal de los archivos del bucket al disco local: contratos
    firmados, soportes de novedades, planillas PILA, evidencias de
    capacitaciones y bibliotecas documentales.

    ------------------------------------------------------------------
    POR QUE 'copy' Y NO 'sync'
    ------------------------------------------------------------------
    'sync' deja el destino identico al origen: si un archivo desaparece
    del bucket, tambien desaparece de la copia local.
    'copy' solo aniade y actualiza; nunca borra.

    RN-19 prohibe el borrado fisico, de modo que del bucket no deberia
    desaparecer nunca nada. Si algo desapareciera, seria un incidente —
    y la copia local es justamente lo que permitiria recuperarlo. 'sync'
    propagaria el incidente en lugar de protegernos de el.

    ------------------------------------------------------------------
    ANTES DE USARLO, una sola vez
    ------------------------------------------------------------------

      1) Instalar rclone y dejarlo accesible desde el PATH (rclone.org).

      2) Configurar el bucket de Railway. El endpoint, la clave de acceso
         y la clave secreta estan en el panel del bucket.

         rclone config
             n) New remote
             name> recuca
             Storage> s3
             provider> Other
             access_key_id>     (del panel de Railway)
             secret_access_key> (del panel de Railway)
             endpoint>          (del panel de Railway)

         rclone guarda estas claves en %APPDATA%\rclone\rclone.conf.
         Conviene protegerlo con:   rclone config password

      3) Comprobar que ve el contenido:   rclone lsd recuca:

      4) Ajustar la seccion CONFIGURACION y ejecutarlo A MANO una vez.
#>

$ErrorActionPreference = 'Stop'

# =========================  CONFIGURACION  ==========================
$Cfg = @{
    Remoto   = 'recuca'                    # nombre dado en 'rclone config'
    Bucket   = 'recuca-archivos'           # nombre del bucket en Railway
    Destino  = 'D:\RespaldosRecuca\archivos'
    Apartado = 'D:\RespaldosRecuca\archivos-reemplazados'
    Raiz     = 'D:\RespaldosRecuca'
}
# ====================================================================

$dirLog = Join-Path $Cfg.Raiz 'bitacora'
foreach ($c in @($Cfg.Destino, $Cfg.Apartado, $dirLog)) {
    if (-not (Test-Path $c)) { New-Item -ItemType Directory -Force -Path $c | Out-Null }
}

$Log    = Join-Path $dirLog ('archivos-{0}.log' -f (Get-Date -Format 'yyyy-MM'))
$Estado = Join-Path $Cfg.Raiz 'ESTADO-ARCHIVOS.txt'

function Escribir {
    param([string]$Texto, [string]$Nivel = 'INFO')
    $linea = '{0}  [{1}]  {2}' -f (Get-Date -Format 'yyyy-MM-dd HH:mm:ss'), $Nivel, $Texto
    Add-Content -Path $Log -Value $linea -Encoding UTF8
    Write-Host $linea
}

function Ejecutar {
    param([string]$Programa, [string[]]$Argumentos, [string]$Etiqueta = 'rclone')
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
    $resultado = if ($Codigo -eq 0) { 'CORRECTO' } else { 'FALLO' }
    $contenido = @"
Ultima copia de archivos : $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')
Resultado                : $resultado
Detalle                  : $Texto
Bitacora                 : $Log
"@
    Set-Content -Path $Estado -Value $contenido -Encoding UTF8
    if ($Codigo -eq 0) { Escribir $Texto 'OK' } else { Escribir $Texto 'ERROR' }
    exit $Codigo
}

Escribir '===== Inicio de la copia de archivos ====='

$rclone = (Get-Command rclone -ErrorAction SilentlyContinue)
if (-not $rclone) { Terminar 'rclone no esta instalado o no esta en el PATH.' 1 }
$rclone = $rclone.Source

$origen   = '{0}:{1}' -f $Cfg.Remoto, $Cfg.Bucket
$apartado = Join-Path $Cfg.Apartado (Get-Date -Format 'yyyyMMdd')

Escribir "Copiando desde $origen hacia $($Cfg.Destino)..."

# --backup-dir : si un archivo cambio en el bucket, la version anterior se
#                aparta en lugar de sobrescribirse. Conserva historia.
# --checksum   : compara por hash y no por fecha. Mas lento y mas fiable.
$cod = Ejecutar -Programa $rclone -Argumentos @(
    'copy', $origen, $Cfg.Destino
    '--backup-dir', $apartado
    '--checksum'
    '--transfers', '4'
    '--stats', '30s'
    '--stats-one-line'
)
if ($cod -ne 0) { Terminar "rclone copy devolvio codigo $cod" 2 }

# ---------- Verificacion: que el destino contenga todo el origen ----------
Escribir 'Verificando integridad con rclone check...'
$cod = Ejecutar -Programa $rclone -Argumentos @('check', $origen, $Cfg.Destino, '--one-way')
if ($cod -ne 0) {
    Terminar "rclone check encontro diferencias (codigo $cod). Revise la bitacora: $Log" 3
}

$archivos = @(Get-ChildItem -Path $Cfg.Destino -Recurse -File -ErrorAction SilentlyContinue)
$peso     = ($archivos | Measure-Object -Property Length -Sum).Sum
if (-not $peso) { $peso = 0 }

Escribir ('Copia local: {0} archivos, {1:N2} GB.' -f $archivos.Count, ($peso / 1GB))
Terminar 'Copia de archivos completada y verificada.' 0
