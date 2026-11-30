@echo off
chcp 65001 >nul
echo ========================================================
echo   COMPILANDO LOS MICROSERVICIOS (genera los .jar)
echo ========================================================
set BASE_DIR=%~dp0
cd /d "%BASE_DIR%"
set MVN="%BASE_DIR%apache-maven-3.9.6\bin\mvn.cmd"
if not exist %MVN% set MVN=mvn

set SERVICES=service-clientes service-agendamiento service-barberos service-servicios service-pagos service-sucursales service-resenas service-promociones service-inventario service-empleados api-gateway
for %%s in (%SERVICES%) do (
    echo.
    echo --- Compilando %%s ---
    cd /d "%BASE_DIR%%%s"
    call %MVN% -q -DskipTests clean package
    if errorlevel 1 (
        echo   ERROR al compilar %%s. Revisa el mensaje de arriba.
    ) else (
        echo   OK %%s
    )
)
cd /d "%BASE_DIR%"
echo.
echo Listo. Ahora ejecuta iniciar_proyecto.bat
pause
