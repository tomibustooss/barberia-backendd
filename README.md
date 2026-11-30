# Barbería Norte - Backend (microservicios Spring Boot)

API Gateway en el puerto 8081 y 10 microservicios (8082 a 8091), cada uno con su base MySQL/MariaDB.
Swagger unificado: http://localhost:8081/swagger-ui.html

## Requisitos
- Java 21
- MySQL o MariaDB en el puerto 3306 (usuario root sin clave). Puedes usar XAMPP o copiar aquí la carpeta `mariadb-10.11.2-winx64` del proyecto original.
- Maven (o copiar aquí la carpeta `apache-maven-3.9.6` del proyecto original).
- PowerShell disponible para generar la clave JWT local al iniciar.

## Cómo levantarlo
1. `compilar_proyecto.bat` (genera los .jar; repetir cada vez que cambies código Java).
2. `iniciar_proyecto.bat` (enciende MariaDB si está aquí, los microservicios y, si encuentra la carpeta `barberia-frontend` al lado, también el frontend).
3. `detener_proyecto.bat` para apagar todo.

Las bases de datos y los datos iniciales se crean al iniciar. El script genera y conserva una clave JWT local en `%LOCALAPPDATA%\BarberiaNorte\jwt-secret.txt`; el archivo no forma parte del repositorio. También puedes definir `BARBERIA_JWT_SECRET` antes de iniciar (mínimo 32 caracteres). Los microservicios escuchan solo en `127.0.0.1`; el frontend y Swagger deben llamar al Gateway por `http://localhost:8081`.

| Rol | Correo | Clave |
|---|---|---|
| Administrador / cliente | Usa las cuentas existentes de tu base de datos MariaDB | — |

El registro público crea exclusivamente cuentas CLIENTE; el rol administrador debe asignarse en el entorno de confianza y no desde el formulario o el navegador.

La disponibilidad usa los parámetros configurables `barberia.horario.inicio`, `barberia.horario.fin` y `barberia.horario.intervalo-minutos` en `service-agendamiento/src/main/resources/application.properties` (por defecto 09:00–20:00, bloques de 30 minutos).

Pruebas: ejecuta `mvn test` dentro de cada microservicio y del API Gateway.
