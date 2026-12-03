# Inicializar usuarios de demostracion en MYSQL LOCAL, sin exponer contrasenas.
# REQUISITO: primero ejecutar database/mysql/01_esquema_mysql_workbench.sql.
param(
    [string]$Servidor = "127.0.0.1",
    [ValidateRange(1,65535)][int]$Puerto = 3306,
    [string]$Base = "veterinaria_huellitas_avance2_entrega_final",
    [string]$Usuario = "root"
)
$ErrorActionPreference = "Stop"
if ($Servidor -notmatch '^[a-zA-Z0-9._-]+$' -or $Base -notmatch '^[a-zA-Z0-9_]+$') {
    throw "Servidor o base de datos no valido."
}
$cuentas = [ordered]@{
    HUELLITAS_ADMIN_PASSWORD = "admin_demo"
    HUELLITAS_RECEPCION_PASSWORD = "recepcion_demo"
    HUELLITAS_VETERINARIO_PASSWORD = "veterinaria_demo1"
}
$nombres = @("DB_URL", "DB_USER", "DB_PASSWORD") + @($cuentas.Keys)
$anteriores = @{}
foreach ($nombre in $nombres) {
    $anteriores[$nombre] = [Environment]::GetEnvironmentVariable($nombre, "Process")
}
function Leer-Clave([string]$mensaje) {
    $segura = Read-Host $mensaje -AsSecureString
    $p = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($segura)
    try { [Runtime.InteropServices.Marshal]::PtrToStringBSTR($p) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($p) }
}
Push-Location (Join-Path $PSScriptRoot "..")
try {
    $env:DB_URL = "jdbc:mysql://${Servidor}:${Puerto}/${Base}?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
    $env:DB_USER = $Usuario
    if (-not $env:DB_PASSWORD) {
        $env:DB_PASSWORD = Leer-Clave "Contrasena local del usuario MySQL $Usuario"
    }
    foreach ($nombre in $cuentas.Keys) {
        $clave = Leer-Clave ("Nueva contrasena para " + $cuentas[$nombre] + " (12 a 72 bytes)")
        if ($clave.Length -lt 12 -or [Text.Encoding]::UTF8.GetByteCount($clave) -gt 72) {
            throw "Cada contrasena demo necesita entre 12 caracteres y 72 bytes UTF-8."
        }
        [Environment]::SetEnvironmentVariable($nombre, $clave, "Process")
        $clave = $null
    }
    Write-Host "Inicializando cuentas demo en $Base (MySQL), sin tocar otras cuentas..."
    & .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
    if ($LASTEXITCODE -ne 0) { throw "Error al arrancar. Revisa el primer error de la consola." }
} finally {
    foreach ($nombre in $nombres) {
        [Environment]::SetEnvironmentVariable($nombre, $anteriores[$nombre], "Process")
    }
    Pop-Location
}
