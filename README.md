# Barbería Norte - Backend (microservicios Spring Boot)

API Gateway en el puerto 8081 y 10 microservicios (8082 a 8091), cada uno con su base MySQL/MariaDB.
Swagger unificado: http://localhost:8081/swagger-ui.html

## Requisitos
- Java 21
- MySQL o MariaDB en el puerto 3306 (usuario root sin clave). Puedes usar XAMPP o copiar aquí la carpeta `mariadb-10.11.2-winx64` del proyecto original.
- Maven (o copiar aquí la carpeta `apache-maven-3.9.6` del proyecto original).

## Cómo levantarlo
1. `compilar_proyecto.bat` (genera los .jar; repetir cada vez que cambies código Java).
2. `iniciar_proyecto.bat` (enciende MariaDB si está aquí, los microservicios y, si encuentra la carpeta `barberia-frontend` al lado, también el frontend).
3. `detener_proyecto.bat` para apagar todo.

Las bases de datos y los datos de prueba se crean solos al iniciar.

| Rol | Correo | Clave |
|---|---|---|
| Administrador | admin@barberia.cl | admin123 |
| Cliente | cliente@barberia.cl | cliente123 |

Pruebas: `mvn test` dentro de cada microservicio. Los cambios de esta entrega están en `CAMBIOS_EP3.md`.
