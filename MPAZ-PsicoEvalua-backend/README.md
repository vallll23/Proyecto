# MPAZ-PsicoEvalua backend

Backend Java/Spring separado del proyecto Android. El primer servicio que se implementa es `identity-service`; los demás se añadirán e integrarán por etapas.

## Stack y compatibilidad

- Java 21+ (Java 25 del JDK de Android Studio también es válido).
- Spring Boot 4.1.0.
- Spring Cloud 2025.1.2, compatible con Spring Boot 4.1.x.
- Maven 3.9.15.
- OpenAPI con springdoc 3.2.1.

## Estado

Implementado en esta etapa: servicio de identidad con cuentas de estudiante, autenticación BCrypt/JWT, perfil `/me`, validaciones, persistencia H2 en archivo, consola H2 solo en perfil `dev`, Actuator, OpenAPI y pruebas.

No implementado todavía: materiales, evaluaciones, gateway, importación de SQLite ni integración Android. No existen endpoints funcionales para esos servicios aún.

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

Los contratos de materiales y evaluaciones todavía son propuestas; no se deben tratar como APIs disponibles hasta que se implementen y prueben.

## Migración SQLite

La app Android y SQLite permanecen intactas durante esta etapa. La base local se conserva; no se importan registros ni se cambia Android a una fuente remota hasta definir y probar una migración que maneje asignaciones históricas sin `estudiante_id` y la ausencia del psicólogo responsable en registros antiguos.
