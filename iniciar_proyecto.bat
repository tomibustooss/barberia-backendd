@echo off
chcp 65001 >nul
echo ========================================================
echo   INICIANDO PROYECTO SISTEMA DE GESTION DE BARBERIA
echo ========================================================

set BASE_DIR=%~dp0
cd /d "%BASE_DIR%"

if not defined BARBERIA_JWT_SECRET (
    for /f "delims=" %%S in ('powershell -NoProfile -Command "$p=Join-Path $env:LOCALAPPDATA BarberiaNorte\jwt-secret.txt; if (!(Test-Path $p)) { [void](New-Item -ItemType Directory -Path (Split-Path $p) -Force); $bytes=New-Object byte[] 48; $rng=[Security.Cryptography.RandomNumberGenerator]::Create(); $rng.GetBytes($bytes); [IO.File]::WriteAllText($p,[Convert]::ToBase64String($bytes)); $rng.Dispose() }; Get-Content $p -Raw"') do set "BARBERIA_JWT_SECRET=%%S"
)
if not defined BARBERIA_JWT_SECRET (
    echo No se pudo crear BARBERIA_JWT_SECRET. Configura una clave segura y vuelve a iniciar.
    pause
    exit /b 1
)

echo [1/3] Verificando base de datos MariaDB...
netstat -ano | findstr :3306 >nul
if %errorlevel% neq 0 (
    if exist "%BASE_DIR%mariadb-10.11.2-winx64\bin\mysqld.exe" (
        echo Iniciando MariaDB en segundo plano...
        start "MariaDB" /min "%BASE_DIR%mariadb-10.11.2-winx64\bin\mysqld.exe" --defaults-file="%BASE_DIR%mariadb-10.11.2-winx64\data\my.ini" --console
        timeout /t 3 /nobreak >nul
    ) else (
        echo No hay MySQL en el puerto 3306. Enciende MySQL en XAMPP o copia la carpeta mariadb-10.11.2-winx64 aqui.
        pause
        exit /b
    )
) else (
    echo MariaDB ya esta en ejecucion en el puerto 3306.
)

echo [2/3] Levantando microservicios...
set SERVICES=service-clientes service-agendamiento service-barberos service-servicios service-pagos service-sucursales service-resenas service-promociones service-inventario service-empleados api-gateway

for %%s in (%SERVICES%) do (
    for /f "delims=" %%j in ('dir /b /s "%BASE_DIR%%%s\target\*.jar" 2^>nul ^| findstr /v "original"') do (
        echo   - Levantando %%s...
        start "%%s" /min java -Xmx256m -jar "%%j"
    )
    timeout /t 1 /nobreak >nul
)

echo [3/3] Levantando el frontend (Vite) y abriendo el navegador...
rem el frontend puede estar en esta misma carpeta o al lado, en barberia-frontend
set FRONT_DIR=
if exist "%BASE_DIR%package.json" set FRONT_DIR=%BASE_DIR%
if exist "%BASE_DIR%..\barberia-frontend\package.json" set FRONT_DIR=%BASE_DIR%..\barberia-frontend
if defined FRONT_DIR (
    start "frontend" cmd /k "cd /d "%FRONT_DIR%" && npm run dev"
) else (
    echo No se encontro el frontend. Abre la carpeta barberia-frontend y ejecuta npm run dev.
)
timeout /t 8 /nobreak >nul
start "" "http://localhost:8081/swagger-ui.html"
start "" "http://localhost:5173"

echo ========================================================
echo   ¡PROYECTO INICIADO CORRECTAMENTE!
echo   - Gateway y Swagger UI: http://localhost:8081/swagger-ui.html
echo   - Pagina Web: http://localhost:5173
echo ========================================================
pause
