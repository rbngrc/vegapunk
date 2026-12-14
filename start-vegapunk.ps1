<#
.SYNOPSIS
    Arranca Vegapunk manualmente (perfil postgres) con la monitorizacion
    de Egghead activa. Lo ejecuta el usuario, en primer plano.

.DESCRIPTION
    - Comprueba que se ejecuta desde el proyecto Vegapunk.
    - Si el puerto 8080 esta ocupado, muestra el PID y sale sin tocar nada.
    - Pide la password de egghead_monitor con Read-Host -AsSecureString
      (nunca se guarda en archivos, argumentos, logs ni en el repositorio).
    - Arranca Maven en primer plano; Ctrl+C lo detiene.
    - Restaura exactamente el estado previo (existencia y valor) de las
      variables de entorno que modifica, o las elimina si no existian.

    OpenCode no debe arrancar, detener ni reiniciar Vegapunk: ver AGENTS.md.
#>
[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'

# 1. Debe ejecutarse desde el proyecto Vegapunk.
$proyecto = $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($proyecto)) {
    $proyecto = (Get-Location).Path
}
$pom = Join-Path $proyecto 'pom.xml'
if (-not (Test-Path $pom)) {
    Write-Host "ERROR: no se encuentra pom.xml en '$proyecto'. Ejecuta este script desde la raiz del proyecto vegapunk." -ForegroundColor Red
    exit 1
}
if ((Get-Content $pom -Raw) -notmatch '<artifactId>vegapunk</artifactId>') {
    Write-Host "ERROR: '$pom' no parece el proyecto Vegapunk." -ForegroundColor Red
    exit 1
}

$mvn = 'C:\tools\maven\apache-maven-3.9.16\bin\mvn.cmd'
if (-not (Test-Path $mvn)) {
    Write-Host "ERROR: no se encuentra Maven en '$mvn'." -ForegroundColor Red
    exit 1
}

# 2. Puerto 8080 libre: nunca se mata ni reinicia el proceso existente.
$escucha = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
if ($escucha) {
    Write-Host "El puerto 8080 ya esta en uso (PID $($escucha.OwningProcess)). Ese proceso no es de este script: no se toca nada." -ForegroundColor Yellow
    Write-Host "Detenlo tu manualmente si quieres arrancar otra instancia."
    exit 1
}

# Estado previo de cada variable que este script puede modificar:
# se guarda si existia y su valor, y se restaura tal cual al finalizar.
$variables = @(
    'EGGHEAD_MONITOR_DB_ENABLED',
    'EGGHEAD_MONITOR_DB_USERNAME',
    'EGGHEAD_MONITOR_DB_PASSWORD',
    'VEGAPUNK_DB_PASSWORD'
)
$originales = @{}
foreach ($variable in $variables) {
    $item = Get-Item "Env:$variable" -ErrorAction SilentlyContinue
    $originales[$variable] = @{
        Existe = $null -ne $item
        Valor  = if ($item) { $item.Value } else { $null }
    }
}

$pushed = $false
$codigoSalida = 1

try {
    # 3. Variables de monitorizacion Egghead, solo para este proceso.
    $env:EGGHEAD_MONITOR_DB_ENABLED = 'true'
    $env:EGGHEAD_MONITOR_DB_USERNAME = 'egghead_monitor'

    $seguraMonitor = Read-Host 'Password de egghead_monitor (EGGHEAD_MONITOR_DB_PASSWORD)' -AsSecureString
    if (-not $seguraMonitor -or $seguraMonitor.Length -eq 0) {
        throw 'La password de egghead_monitor no puede estar vacia.'
    }
    $env:EGGHEAD_MONITOR_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $seguraMonitor).Password

    # Password del DataSource principal si la sesion aun no la define.
    if ([string]::IsNullOrEmpty($env:VEGAPUNK_DB_PASSWORD)) {
        $seguraPrincipal = Read-Host 'Password principal de Vegapunk (VEGAPUNK_DB_PASSWORD)' -AsSecureString
        if (-not $seguraPrincipal -or $seguraPrincipal.Length -eq 0) {
            throw 'La password principal de Vegapunk no puede estar vacia.'
        }
        $env:VEGAPUNK_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $seguraPrincipal).Password
    }

    # 4. Arranque en primer plano (perfil postgres). Ctrl+C lo detiene.
    Push-Location $proyecto
    $pushed = $true
    Write-Host ''
    Write-Host 'Arrancando Vegapunk en http://localhost:8080 (perfil postgres, monitorizacion Egghead activa).' -ForegroundColor Green
    Write-Host 'Pulsa Ctrl+C para detenerlo.'
    Write-Host ''
    & $mvn 'spring-boot:run' '-Dspring-boot.run.profiles=postgres'
    $codigoSalida = $LASTEXITCODE
}
catch {
    Write-Host "ERROR: $($_.Exception.Message)" -ForegroundColor Red
    $codigoSalida = 1
}
finally {
    # 5. Restaurar exactamente el estado previo de las 4 variables:
    # mismo valor si existian; eliminarlas solo si antes no existian.
    foreach ($variable in $variables) {
        $original = $originales[$variable]
        if ($original.Existe -and -not [string]::IsNullOrEmpty($original.Valor)) {
            Set-Item "Env:$variable" $original.Valor
        } else {
            Remove-Item "Env:$variable" -ErrorAction SilentlyContinue
        }
    }
    if ($pushed) {
        Pop-Location -ErrorAction SilentlyContinue
    }
}

# 6. Mensaje claro si el arranque fallo.
if ($codigoSalida -ne 0) {
    Write-Host ''
    Write-Host "ERROR: Vegapunk termino con codigo $codigoSalida. Revisa los mensajes anteriores (sin secretos)." -ForegroundColor Red
    exit $codigoSalida
}

Write-Host ''
Write-Host 'Vegapunk detenido correctamente.'
