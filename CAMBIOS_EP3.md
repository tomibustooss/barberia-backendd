# Cambios de integración (EP3)

Este zip no trae las carpetas pesadas `mariadb-10.11.2-winx64`, `apache-maven-3.9.6` ni `node_modules`.
Para usarlo, descomprímelo **encima** de tu carpeta actual del proyecto y acepta reemplazar los archivos.
Después ejecuta `compilar_proyecto.bat` (genera los .jar nuevos) y luego `iniciar_proyecto.bat`.

## Archivos modificados

| Archivo | Qué se cambió |
|---|---|
| api-gateway/src/main/resources/application.yml | Ruta `/auth/**` hacia service-clientes (el login daba 404) y CORS común para todos los servicios |
| service-clientes/src/main/resources/data.sql | Hash BCrypt correctos para admin123 y cliente123; si la base ya existía, los corrige al iniciar |
| service-clientes/.../security/SecurityConfig.java | `GET /clientes/{id}` público: service-agendamiento lo necesita para validar la cita |
| service-clientes/.../model/Cliente.java | La contraseña ya no aparece en las respuestas JSON |
| service-barberos/.../model/Barbero.java | La contraseña ya no aparece en las respuestas JSON |
| service-clientes/src/test/resources/application-test.properties | Las pruebas no cargan el data.sql de MySQL |
| service-sucursales y service-promociones (application.yml + data.sql nuevo) | Datos de demostración en la base |
| src/services/barberiaApi.js | Adaptadores backend → vista, headers corregidos, reserva solo con sesión de CLIENTE y sin id inventado |
| src/context/AuthContext.jsx | La sesión se lee antes del primer render (F5 ya no manda al login) y se revisa el vencimiento del JWT |
| src/pages/BookingPage.jsx | La cita envía el costo del servicio |
| src/main.jsx | Importa el JS de Bootstrap (el menú en celular no abría) |
| webpack.karma.config.cjs | Arreglo para que Karma encuentre los módulos (`npm test`) |
| iniciar_proyecto.bat | Levanta el frontend con Vite en vez de abrir index.html |

## Archivos nuevos

- `compilar_proyecto.bat`: compila todos los microservicios con el Maven incluido.
- `src/tests/integracion.spec.js`: 11 pruebas nuevas (adaptadores, reserva por rol, JWT y rutas protegidas).
- `CAMBIOS_EP3.md`: este archivo.
