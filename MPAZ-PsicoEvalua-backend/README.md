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

Implementado: `evaluation-service` con persistencia H2 independiente, asignaciones, códigos, estados, respuestas, observaciones, revisión y trazabilidad. La creación de asignaciones valida el ID contra `identity-service` usando el JWT del psicólogo y toma el nombre desde la cuenta autenticada.

Implementado: `api-gateway` en el puerto 8080 con rutas hacia los tres servicios.

Importación aplicada sobre una copia de solo lectura: 5 instrumentos, 5 evaluaciones archivadas con `student_id = NULL` y 1 traza; no se importaron cuentas de usuario y quedaron 0 asignaciones activas.

Android usa el backend como almacenamiento activo y no recurre a SQLite cuando el servidor no está disponible. La base SQLite del dispositivo se conserva intacta como respaldo. La variante debug usa `http://10.0.2.2:8080/`; release requiere configurar `psicoevaluaReleaseApiBaseUrl`.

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
- `GET /api/v1/users/students`: lista estudiantes para psicólogos autenticados; otros roles reciben 403.

Materiales implementados:

- `GET /api/v1/materials`: consulta disponible para psicólogo y estudiante autenticado.
- `GET /api/v1/materials/{id}`: consulta el detalle.
- `POST /api/v1/materials`: crea un instrumento; requiere rol de psicólogo.
- `PUT /api/v1/materials/{id}`: modifica un instrumento; requiere rol de psicólogo.

Evaluaciones implementadas:

- `POST /api/v1/assignments`: crea una asignación; requiere psicólogo y valida `studentId` contra Identity Service.
- `GET /api/v1/assignments`: lista asignaciones según el rol autenticado.
- `GET /api/v1/assignments/{id}`: consulta una asignación si el usuario es dueño.
- `POST /api/v1/assignments/redeem`: canjea un código como estudiante autenticado.
- `POST /api/v1/assignments/{id}/responses`: registra respuestas y finaliza.
- `POST /api/v1/assignments/{id}/observation`: guarda observación y revisión.
- `GET /api/v1/assignments/audit`: consulta trazabilidad; requiere psicólogo autenticado.
- `POST /api/v1/assignments/audit`: registra trazabilidad usando la identidad del JWT.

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

La base SQLite original y Android se conservan intactos. Los registros históricos importados se guardan en tablas de archivo, con `student_id` y `psychologist_id` sin asignar; no se exponen como asignaciones activas ni se pueden canjear por estudiantes. Las cuentas SQLite se omiten, por lo que sus hashes no se migran.

### Importador offline

El módulo `sqlite-migration` lee SQLite en modo de solo lectura y **nunca importa la tabla `usuarios`**. Copia instrumentos a `materials-service` y conserva la trazabilidad y, si se autoriza explícitamente, las evaluaciones seleccionadas en tablas `legacy_*` del H2 de evaluación. Las evaluaciones archivadas no se exponen como asignaciones activas ni se atribuyen a una cuenta; la trazabilidad archivada solo se consulta mediante el endpoint protegido para psicólogos.

1. Crea una copia separada del archivo SQLite con `migration-copy` o `.copy.` en el nombre. Conserva el original sin cambios.
2. Deja que Materials y Evaluation creen sus bases H2; luego detén esos dos servicios antes de ejecutar el importador, porque este abre directamente los archivos. Identity no necesita detenerse ni se modifica.
3. Desde la raíz del backend, ejecuta primero un dry run:

```powershell
mvn -pl sqlite-migration exec:java "-Dexec.args=--source-copy=$env:USERPROFILE\.copilot\session-state\<sesion>\files\psicoevalua-migration-copy.db --materials-url=jdbc:h2:file:.\materials-service\data\materials-db --evaluation-url=jdbc:h2:file:.\evaluation-service\data\evaluation-db"
```

El dry run informa conteos SQLite y H2 sin insertar filas. Debe ejecutarse con `materials-service` y `evaluation-service` detenidos para liberar sus archivos H2. Sin variables de entorno, el importador se conecta como `sa` con contraseña vacía; para otras credenciales lee `MATERIALS_DB_USERNAME`, `MATERIALS_DB_PASSWORD`, `EVALUATION_DB_USERNAME` y `EVALUATION_DB_PASSWORD` del entorno sin mostrarlas. No definas las variables de contraseña si están vacías.

Solo después de revisar los conteos y el modo, añade `--historical-mode=skip|archive --apply`. El importador crea respaldos H2 en `data/migration-backups` por defecto (o en `--backup-dir`), detecta conflictos antes de escribir, omite registros idénticos ya importados y muestra conteos posteriores. Si una ejecución se interrumpe entre las dos bases H2, se puede repetir tras revisar el informe; los registros idénticos no se duplican.

La importación sobre una copia de solo lectura se completó: se omitieron 2 usuarios y se copiaron 5 instrumentos, 5 evaluaciones a `legacy_assignment_archive` y 1 traza a `legacy_traceability_archive`. H2 quedó con 0 asignaciones activas; un dry run posterior confirmó 0 inserciones adicionales.

El cliente Android configura Retrofit contra `http://10.0.2.2:8080/` en la variante debug y almacena el JWT cifrado con una clave de Android Keystore. En la app principal, SQLite queda como respaldo intacto y no se usa como fallback de autenticación ni de operaciones. Las asignaciones, materiales y trazabilidad activa se guardan en H2; los historiales importados siguen archivados y sin asignación.
