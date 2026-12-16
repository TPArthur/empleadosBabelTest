# API de Empleados (Spring Boot 3.4.6)

Proyecto de ejemplo con CRUD de empleados, base H2, validaciones, excepciones propias,
Swagger, Spring Security, logs configurados por properties, registro de headers,
health check con Actuator y pipeline CI/CD.

## Stack

| Tema | Implementación |
|---|---|
| Framework | Spring Boot 3.4.6, Java 17, Maven |
| Persistencia | Spring Data JPA / Hibernate, H2 en memoria, `data.sql` con 8 empleados |
| CRUD | `EmpleadoController`, `EmpleadoService`, `EmpleadoRepository` |
| Validación | Bean Validation en `EmpleadoRequest` (con mensajes en español) |
| Excepciones | `RecursoNoEncontradoException`, `EmailDuplicadoException`, `ParametroInvalidoException` + `GlobalExceptionHandler` (RFC 7807) |
| Swagger | springdoc-openapi, con botón Authorize (Basic) |
| Seguridad | Spring Security, HTTP Basic, roles USER y ADMIN, sin estado |
| Logs | `application.properties` (niveles, archivo con rotación, patrón con ID de correlación) |
| Headers en logs | `RequestLoggingFilter` (enmascara Authorization y Cookie) |
| Health check | Actuator: `/actuator/health` (liveness y readiness incluidos) |
| CI/CD | GitHub Actions: build, pruebas, imagen Docker, escaneo Trivy, publicación en GHCR |

## Ejecutar

    mvn spring-boot:run          # o: mvn clean package && java -jar target/empleados-api-1.0.0.jar
    mvn test

Docker:

    docker build -t empleados-api .
    docker run -p 8080:8080 -e ADMIN_PASSWORD=cambiame -e USER_PASSWORD=cambiame2 empleados-api

## URLs

| | URL |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |
| Health | http://localhost:8080/actuator/health (público) |
| Liveness / readiness | /actuator/health/liveness y /actuator/health/readiness |

## Usuarios de demostración

| Usuario | Clave por defecto | Rol | Puede |
|---|---|---|---|
| `admin` | `admin123` | ADMIN | Leer, crear, actualizar y eliminar |
| `usuario` | `usuario123` | USER | Solo leer |

Se cambian con las variables de entorno `ADMIN_PASSWORD` y `USER_PASSWORD`.

## Endpoints

| Método | Ruta | Éxito | Errores posibles |
|---|---|---|---|
| GET | `/api/v1/empleados?page=0&size=10&sort=salario,desc&departamento=TI` | 200 | 400, 401 |
| GET | `/api/v1/empleados/{id}` | 200 | 400, 401, 404 |
| POST | `/api/v1/empleados` | 201 + `Location` | 400, 401, 403, 409 |
| PUT | `/api/v1/empleados/{id}` | 200 | 400, 401, 403, 404, 409 |
| DELETE | `/api/v1/empleados/{id}` | 204 | 401, 403, 404 |

## Códigos HTTP usados

| Código | Cuándo |
|---|---|
| 200 | Lectura o actualización correcta |
| 201 | Empleado creado (encabezado `Location`) |
| 204 | Eliminado |
| 400 | Validación, JSON mal formado, id no numérico, campo de orden no permitido |
| 401 | Sin credenciales o credenciales inválidas |
| 403 | Autenticado, pero sin rol ADMIN |
| 404 | El empleado o la ruta no existen |
| 405 / 415 | Método o tipo de contenido no soportado |
| 409 | Email duplicado |
| 500 | Error no controlado (se registra con su stack trace, sin exponer detalles) |

## Ejemplos con curl

    # Listar (usuario o admin)
    curl -u usuario:usuario123 "http://localhost:8080/api/v1/empleados?page=0&size=5&sort=salario,desc"

    # Crear (solo admin)
    curl -i -u admin:admin123 -X POST http://localhost:8080/api/v1/empleados \
      -H "Content-Type: application/json" \
      -H "X-Correlation-ID: prueba-001" \
      -d '{"nombre":"Laura","apellido":"Mora","email":"laura.mora@empresa.com","departamento":"TI","salario":4500.00,"fechaIngreso":"2024-03-01"}'

    # Validación fallida (400)
    curl -i -u admin:admin123 -X POST http://localhost:8080/api/v1/empleados \
      -H "Content-Type: application/json" \
      -d '{"nombre":"","email":"mal","salario":-1}'

    # Sin permiso (403)
    curl -i -u usuario:usuario123 -X DELETE http://localhost:8080/api/v1/empleados/1

    # Health
    curl http://localhost:8080/actuator/health

Respuesta de error de validación:

    {
      "type": "about:blank",
      "title": "Error de validación",
      "status": 400,
      "detail": "Los datos enviados no son válidos",
      "instance": "/api/v1/empleados",
      "errores": {
        "nombre": "El nombre es obligatorio",
        "email": "El email no tiene un formato válido",
        "salario": "El salario debe ser mayor que cero"
      }
    }

## Logs

Archivo: `logs/empleados.log` (rotación a 10 MB, 14 días, tope de 200 MB). Cada línea lleva el ID de correlación.

    10:15:30.123 INFO  [prueba-001] c.e.e.w.RequestLoggingFilter - --> POST /api/v1/empleados
    10:15:30.124 INFO  [prueba-001] c.e.e.w.RequestLoggingFilter - Headers: {Authorization=****, Content-Type=application/json, X-Correlation-ID=prueba-001, ...}
    10:15:30.180 INFO  [prueba-001] c.e.e.service.EmpleadoService - Empleado creado id=9
    10:15:30.185 INFO  [prueba-001] c.e.e.w.RequestLoggingFilter - <-- 201 POST /api/v1/empleados (62 ms)

- El header `X-Correlation-ID` se reutiliza si llega (valores simples) o se genera, y se devuelve en la respuesta.
- Para desactivar el registro de headers: `app.logging.headers.enabled=false`.
- Para ver el SQL: descomenta `logging.level.org.hibernate.SQL=DEBUG` en `application.properties`.
- Los health checks no se registran, para no llenar el log.

## Estructura

    src/main/java/com/example/empleados
      EmpleadosApplication.java
      config/        SecurityConfig, OpenApiConfig
      controller/    EmpleadoController
      dto/           EmpleadoRequest, EmpleadoResponse, PageResponse
      exception/     excepciones propias
      model/         Empleado (entidad JPA)
      repository/    EmpleadoRepository
      service/       EmpleadoService
      web/           GlobalExceptionHandler, RequestLoggingFilter
    src/main/resources  application.properties, data.sql
    src/test/java       EmpleadoControllerTest (14 pruebas)
    Dockerfile
    .github/workflows/ci-cd.yml

## Pipeline CI/CD (GitHub Actions)

1. **build-test:** en cada push y pull request, `mvn verify` con Java 17 y caché de Maven.
2. **docker:** solo en `main`, construye la imagen, la escanea con Trivy (solo reporte al inicio) y la publica en GHCR.
3. **deploy:** plantilla comentada, con entorno que exige aprobación.

## Antes de usarlo en producción

- H2 en memoria pierde los datos al reiniciar: cambia a Oracle, DB2, PostgreSQL o MySQL y usa migraciones con Flyway o Liquibase (`ddl-auto=validate`).
- Las claves de demostración están en memoria: usa un gestor de secretos, y para un API real, OAuth2 / JWT con un proveedor de identidad en lugar de Basic.
- Sirve la API solo por HTTPS.
- Protege `/swagger-ui` y los endpoints de Actuator que expongas fuera de tu red.
- Los headers pueden contener datos personales: revisa qué registras en producción.
