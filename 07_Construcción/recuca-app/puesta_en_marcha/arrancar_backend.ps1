# ---------------------------------------------------------------------------
# Arranca el backend de Recuca leyendo las variables desde .env
#
# POR QUE EXISTE. application.yml resuelve todos los secretos con ${VARIABLE},
# es decir, variables de entorno; y Spring Boot NO lee archivos .env por si
# solo. Sin este guion habria que exportar seis variables a mano en cada
# terminal nueva, y olvidar una produce un fallo de arranque poco claro.
#
# Es una comodidad de DESARROLLO. No cambia nada de produccion: alli las
# variables las inyecta el gestor de secretos del despliegue, como exige
# RF-USR-14. El .env sigue fuera del repositorio.
#
#   Uso:  .\puesta_en_marcha\arrancar_backend.ps1
# ---------------------------------------------------------------------------
$ErrorActionPreference = "Stop"

$raiz    = Split-Path -Parent $PSScriptRoot
$archivo = Join-Path $raiz ".env"

if (-not (Test-Path $archivo)) {
    Write-Host "No existe .env en $raiz" -ForegroundColor Red
    Write-Host "Copie .env.ejemplo a .env y complete los valores vacios." -ForegroundColor Yellow
    exit 1
}

$cargadas = 0
foreach ($linea in Get-Content $archivo) {
    $l = $linea.Trim()
    if ($l -eq "" -or $l.StartsWith("#")) { continue }

    $corte = $l.IndexOf("=")
    if ($corte -lt 1) { continue }

    $nombre = $l.Substring(0, $corte).Trim()
    $valor  = $l.Substring($corte + 1).Trim()

    # Se corta en el PRIMER '=' a proposito: una clave en base64 puede
    # terminar en '=' y partirla por el ultimo la dejaria truncada.
    if ($valor.Length -ge 2 -and $valor.StartsWith('"') -and $valor.EndsWith('"')) {
        $valor = $valor.Substring(1, $valor.Length - 2)
    }

    [Environment]::SetEnvironmentVariable($nombre, $valor, "Process")
    $cargadas++
}

Write-Host "$cargadas variables cargadas desde .env" -ForegroundColor Green

# Comprobacion temprana: sin estas, el arranque falla mas adelante con un
# mensaje mucho menos claro que este. Las de Hik-Connect (M07), OpenSign (M15)
# y Gotenberg (M04, DEC-202) no tienen valor por omision en application.yml:
# sin ellas Spring no arranca, aunque no se vaya a sincronizar, firmar ni
# generar contratos. Las del correo (RECUCA_SMTP_*) son opcionales.
$obligatorias = @("RECUCA_BD_URL", "RECUCA_BD_USUARIO", "RECUCA_BD_CLAVE", "RECUCA_CLAVE_DATOS_SENSIBLES",
                  "RECUCA_HIKCONNECT_URL", "RECUCA_HIKCONNECT_APP_KEY", "RECUCA_HIKCONNECT_APP_SECRET",
                  "RECUCA_OPENSIGN_URL", "RECUCA_OPENSIGN_APP_ID", "RECUCA_OPENSIGN_CORREO", "RECUCA_OPENSIGN_CLAVE",
                  "RECUCA_GOTENBERG_URL")
$faltan = $obligatorias | Where-Object { [string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($_, "Process")) }

if ($faltan) {
    Write-Host "Faltan valores en .env: $($faltan -join ', ')" -ForegroundColor Red
    exit 1
}

if ([string]::IsNullOrWhiteSpace($env:JAVA_HOME)) {
    Write-Host "JAVA_HOME no esta definida. mvnw.cmd la exige." -ForegroundColor Red
    Write-Host "Vea el paso 2 de la guia GUIA_DESDE_CERO.md" -ForegroundColor Yellow
    exit 1
}

Push-Location $raiz
try {
    # Sin este paso, spring-boot:run -pl backend/recuca-arranque toma los
    # modulos hermanos (compartido, seguridad, empleados) de los jar que haya en
    # ~/.m2, que pueden ser de dias atras, y NO del codigo que se acaba de
    # editar. El backend arranca "bien" corriendo codigo viejo (DEC-141).
    & .\mvnw.cmd -q -pl backend/recuca-arranque -am install -DskipTests
    if ($LASTEXITCODE -ne 0) {
        Write-Host "Fallo la compilacion: no se arranca." -ForegroundColor Red
        exit $LASTEXITCODE
    }
    & .\mvnw.cmd -pl backend/recuca-arranque spring-boot:run
}
finally {
    Pop-Location
}
