# Crea la base "cine" en PostgreSQL 18 (puerto 5432) y carga bd.sql.
# Uso: .\crear-bd.ps1        (pide la clave del usuario postgres)
$psql = "C:\Program Files\PostgreSQL\18\bin\psql.exe"
$bd   = Join-Path $PSScriptRoot "bd.sql"

$clave = Read-Host "Clave del usuario postgres" -AsSecureString
$env:PGPASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
    [Runtime.InteropServices.Marshal]::SecureStringToBSTR($clave))

$existe = & $psql -h localhost -p 5432 -U postgres -w -tAc "SELECT 1 FROM pg_database WHERE datname = 'cine'"
if ($LASTEXITCODE -ne 0) { Write-Host "No se pudo conectar: revisa la clave." -ForegroundColor Red; exit 1 }
if ($existe -ne "1") {
    & $psql -h localhost -p 5432 -U postgres -w -c "CREATE DATABASE cine"
}
& $psql -h localhost -p 5432 -U postgres -w -d cine -v ON_ERROR_STOP=1 -f $bd
if ($LASTEXITCODE -eq 0) {
    Write-Host "Base 'cine' lista. Usa esa misma clave en DB_CLAVE (archivo .env) y reinicia el backend." -ForegroundColor Green
}
Remove-Item Env:PGPASSWORD
