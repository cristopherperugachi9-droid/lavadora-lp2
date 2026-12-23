# Crea la base "lavadora" en PostgreSQL 18 (puerto 5432) y carga los dos scripts:
#   bd-base.sql  tablas del proyecto base (usuario para el login, y las del cine)
#   bd.sql       las 2 tablas del modulo: bahia y turno
# Si la base ya tenia datos, los scripts borran esas tablas y las crean de nuevo.
# Uso: .\crear-bd.ps1        (pide la clave del usuario postgres)
$psql = "C:\Program Files\PostgreSQL\18\bin\psql.exe"

$clave = Read-Host "Clave del usuario postgres" -AsSecureString
$env:PGPASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
    [Runtime.InteropServices.Marshal]::SecureStringToBSTR($clave))
# Los scripts estan en UTF-8 (tildes); sin esto psql usa la codificacion de Windows.
$env:PGCLIENTENCODING = "UTF8"

$existe = & $psql -h localhost -p 5432 -U postgres -w -tAc "SELECT 1 FROM pg_database WHERE datname = 'lavadora'"
if ($LASTEXITCODE -ne 0) { Write-Host "No se pudo conectar: revisa la clave." -ForegroundColor Red; exit 1 }
if ($existe -ne "1") {
    & $psql -h localhost -p 5432 -U postgres -w -c "CREATE DATABASE lavadora ENCODING 'UTF8' TEMPLATE template0"
}
foreach ($script in "bd-base.sql", "bd.sql") {
    & $psql -h localhost -p 5432 -U postgres -w -d lavadora -q -v ON_ERROR_STOP=1 -f (Join-Path $PSScriptRoot $script)
    if ($LASTEXITCODE -ne 0) { Write-Host "Error al ejecutar $script." -ForegroundColor Red; exit 1 }
}
Write-Host "Base 'lavadora' lista. Usa esa misma clave en DB_CLAVE (archivo .env) y reinicia el backend." -ForegroundColor Green
Remove-Item Env:PGPASSWORD
