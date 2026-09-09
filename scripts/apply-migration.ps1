<#
.SYNOPSIS
    Applies pending Flyway database migrations using the Maven plugin.
.DESCRIPTION
    This script runs the 'flyway:migrate' goal, which connects to the database
    and applies any new versioned migrations found in the migration directory.
.EXAMPLE
    .\apply-migrations.ps1
#>

Write-Host "Ejecutando el comando de migración de Flyway..." -ForegroundColor Green

# Llama al Maven Wrapper con el objetivo 'flyway:migrate'
& .\mvnw.cmd flyway:migrate

# Comprobamos el resultado del último comando
if ($LASTEXITCODE -eq 0) {
    Write-Host "Comando de migración de Flyway completado con éxito." -ForegroundColor Green
} else {
    Write-Host "El comando de migración de Flyway ha fallado. Revisa los logs." -ForegroundColor Red
}