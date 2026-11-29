# MPAZ-PsicoEvalua backend

Backend Java/Spring separado del proyecto Android. Incluye identidad, materiales, evaluaciones y una entrada API Gateway.

## Stack y compatibilidad

- Java 21+ (Java 25 del JDK de Android Studio también es válido).
- Spring Boot 4.1.0.
- Spring Cloud 2025.1.2, compatible con Spring Boot 4.1.x.
- Maven 3.9.15.
- OpenAPI con springdoc 3.2.1.

## Estado

Implementado: `identity-service` con cuentas de estudiante, autenticación BCrypt/JWT, perfil `/me`, validaciones, persistencia H2 en archivo, consola H2 solo en perfil `dev`, Actuator, OpenAPI y pruebas.

Implementado: `materials-service` con persistencia H2 independiente, consulta y modificación de instrumentos por psicólogo, lectura por psicólogo y estudiante, validaciones, Actuator, OpenAPI y pruebas.

Implementado: `evaluation-service` con persistencia H2 independiente, asignaciones, códigos, estados, respuestas, observaciones y revisión.

Implementado: `api-gateway` en el puerto 8080 con rutas hacia los tres servicios.

No implementado todavía: importación completa de SQLite al backend y sustitución total de los repositorios locales en Android.

## Ejecutar identity-service

Desde PowerShell, en `identity-service`:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:JWT_SECRET = [Convert]::ToBase64String([byte[]]::new(32))
..\..\.maven\apache-maven-3.9.15\bin\mvn.cmd spring-boot:run
```

Para desarrollo estable, genera una clave aleatoria de 32 bytes y guárdala en un gestor local de secretos o variable de entorno persistente. No reutilices el secreto mostrado en un ejemplo ni lo subas al repositorio. La aplicación falla explícitamente al iniciar si falta `JWT_SECRET`.

El servicio escucha en `http://localhost:8081`:

- OpenAPI UI: `/swagger-ui.html`
- OpenAPI JSON: `/v3/api-docs`
- H2 console (solo perfil dev): `/h2-console`; JDBC `jdbc:h2:file:./data/identity-db`, usuario `sa`, contraseña vacía por defecto en desarrollo.
- Health: `/actuator/health`

Para crear el primer psicólogo, define `BOOTSTRAP_PSYCHOLOGIST_ENABLED=true`, `BOOTSTRAP_PSYCHOLOGIST_NAME`, `BOOTSTRAP_PSYCHOLOGIST_EMAIL` y `BOOTSTRAP_PSYCHOLOGIST_PASSWORD` en el entorno del proceso. No existe registro público con rol de psicólogo.

## API implementada

- `POST /api/v1/auth/students`: crea exclusivamente cuentas de estudiante.
- `POST /api/v1/auth/login`: autentica y emite JWT.
- `GET /api/v1/users/me`: devuelve el perfil asociado al subject del token.

Materiales implementados:

- `GET /api/v1/materials`: consulta disponible para psicólogo y estudiante autenticado.
- `GET /api/v1/materials/{id}`: consulta el detalle.
- `POST /api/v1/materials`: crea un instrumento; requiere rol de psicólogo.
- `PUT /api/v1/materials/{id}`: modifica un instrumento; requiere rol de psicólogo.

Evaluaciones implementadas:

- `POST /api/v1/assignments`: crea una asignación; requiere psicólogo.
- `GET /api/v1/assignments`: lista asignaciones según el rol autenticado.
- `GET /api/v1/assignments/{id}`: consulta una asignación si el usuario es dueño.
- `POST /api/v1/assignments/redeem`: canjea un código como estudiante autenticado.
- `POST /api/v1/assignments/{id}/responses`: registra respuestas y finaliza.
- `POST /api/v1/assignments/{id}/observation`: guarda observación y revisión.

## Ejecutar los servicios

Genera una clave JWT una vez y reutiliza exactamente el mismo `JWT_SECRET` en los cuatro servicios:

```powershell
$env:JAVA_HOME='C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot'
$env:JWT_SECRET=[Convert]::ToBase64String([byte[]]::new(32))
```

Ejecuta cada módulo en una terminal independiente desde `MPAZ-PsicoEvalua-backend`:

```powershell
$maven="$env:USERPROFILE\.maven\apache-maven-3.9.15\bin\mvn.cmd"
& $maven -f identity-service\pom.xml spring-boot:run
& $maven -f materials-service\pom.xml spring-boot:run
& $maven -f evaluation-service\pom.xml spring-boot:run
& $maven -f api-gateway\pom.xml spring-boot:run
```

## Migración SQLite

La app Android y SQLite permanecen intactas durante esta etapa. La base local se conserva; no se importan registros ni se cambia Android a una fuente remota hasta definir y probar una migración que maneje asignaciones históricas sin `estudiante_id` y la ausencia del psicólogo responsable en registros antiguos.
