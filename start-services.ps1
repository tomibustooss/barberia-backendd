# ============================================================
# start-services.ps1  —  Barbería Norte · Evaluación Parcial 3
# Inicia todos los microservicios Spring Boot + el API Gateway
# ============================================================

$baseDir = Split-Path -Parent $MyInvocation.MyCommand.Path

$services = @(
    @{ Name = "service-clientes";      Port = 8082 },
    @{ Name = "service-agendamiento";  Port = 8083 },
    @{ Name = "service-barberos";      Port = 8084 },
    @{ Name = "service-servicios";     Port = 8085 },
    @{ Name = "service-pagos";         Port = 8086 },
    @{ Name = "service-sucursales";    Port = 8087 },
    @{ Name = "service-resenas";       Port = 8088 },
    @{ Name = "service-promociones";   Port = 8089 },
    @{ Name = "service-inventario";    Port = 8090 },
    @{ Name = "service-empleados";     Port = 8091 },
    @{ Name = "api-gateway";           Port = 8081 }
)

Write-Host ""
Write-Host "=====================================================" -ForegroundColor Cyan
Write-Host "  Barberia Norte — Iniciando microservicios..." -ForegroundColor Cyan
Write-Host "=====================================================" -ForegroundColor Cyan
Write-Host ""

foreach ($s in $services) {
    $name = $s.Name
    $port = $s.Port
    $conn = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue

    if (-not $conn) {
        $jarPath = Get-ChildItem -Path "$baseDir\$name\target\*.jar" `
                   | Where-Object { $_.Name -notlike "*original*" } `
                   | Select-Object -First 1 -ExpandProperty FullName

        if ($jarPath) {
            Write-Host "  Iniciando $name en puerto $port..." -ForegroundColor Yellow
            Start-Process -FilePath "java" `
                -ArgumentList "-Xmx256m", "-jar", "`"$jarPath`"" `
                -WorkingDirectory "$baseDir\$name" `
                -WindowStyle Minimized
            Start-Sleep -Seconds 2
        } else {
            Write-Host "  [ADVERTENCIA] No se encontro JAR para $name. Ejecute mvn package primero." -ForegroundColor Red
        }
    } else {
        Write-Host "  $name ya esta escuchando en puerto $port." -ForegroundColor Green
    }
}

Write-Host ""
Write-Host "=====================================================" -ForegroundColor Cyan
Write-Host "  API Gateway:  http://localhost:8081" -ForegroundColor White
Write-Host "  Swagger UI:   http://localhost:8081/swagger-ui.html" -ForegroundColor White
Write-Host "  Frontend:     npm run dev  (puerto 5173)" -ForegroundColor White
Write-Host "=====================================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "  Credenciales de demo:" -ForegroundColor DarkGray
Write-Host "  Admin:   admin@barberia.cl   / admin123" -ForegroundColor DarkGray
Write-Host "  Cliente: cliente@barberia.cl / cliente123" -ForegroundColor DarkGray
Write-Host ""
