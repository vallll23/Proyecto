# Informe de refactorización y preparación para backend

## Alcance actual

La aplicación sigue siendo un único módulo Android con Jetpack Compose y SQLite local. No se conectó un backend ni una base de datos externa. Las cuentas y registros precargados, materiales, asignaciones, actividades, respuestas, observaciones, resultados y trazabilidad siguen almacenándose localmente.

## Correcciones de la rúbrica

- Las rutas de psicólogo y estudiante comprueban el rol autenticado. El perfil requiere una sesión activa y presenta únicamente el usuario de esa sesión.
- El cierre de sesión limpia el usuario activo y retira la pila de navegación privada.
- La navegación inferior conserva la pantalla principal del rol activo como raíz, evitando que el alumno comparta las rutas iniciales del psicólogo.
- El registro público solo crea cuentas de estudiante. Las cuentas de psicólogo requieren provisión institucional; se conserva la cuenta inicial ya existente.
- El estudiante dispone de acceso a su perfil desde la navegación principal.
- Las nuevas asignaciones guardan `usuarios.id` del estudiante, elegido desde las cuentas locales registradas.
- En la creación de una aplicación, el curso se selecciona desde un desplegable con opciones de 1.º a 8.º básico.
- El canje valida propietario, estado de la aplicación y disponibilidad del instrumento. El cambio a `EN_DESARROLLO` es condicional al ID del estudiante y al estado actual.
- Las pantallas de instrucciones y cuestionario consultan la asignación por ID de aplicación e ID del usuario autenticado. El guardado de respuestas también exige que la aplicación pertenezca al estudiante y esté en desarrollo.
- La validación distingue código inexistente, código de otro estudiante, código utilizado e instrumento no disponible.
- El cálculo de puntajes se movió a dominio; SQLite ya no contiene esa regla de negocio.

## Capas incorporadas

- **Presentación:** las pantallas Compose dependen de `PsicoEvaluaRepository`, no de `DatabaseHelper`.
- **Dominio:** `domain/model` contiene los modelos internos, `domain/repository` define los contratos y `domain/usecase` contiene el canje y el cálculo de puntaje.
- **Datos locales:** `LocalPsicoEvaluaRepository` adapta los contratos a `DatabaseHelper`; SQLite continúa siendo la fuente activa.
- **Comunicación futura:** Retrofit está incorporado como dependencia. `RetrofitProvider` toma `psicoevaluaApiBaseUrl` desde una propiedad Gradle externa y falla explícitamente si está vacía. `ApiResult` define tipos para respuestas HTTP, fallos de red y fallos inesperados.

No hay endpoints, DTO de red, repositorio remoto ni autenticación por token porque todavía no existe un contrato de backend. No se envían solicitudes HTTP desde la app.

## Operaciones que dependían de SQLite

- Alta de cuentas de estudiante, autenticación local y trazabilidad de inicio de sesión.
- Lectura, creación y modificación de instrumentos/materiales.
- Creación de asignaciones, generación y búsqueda de códigos, lectura de listas y detalles.
- Transición de estado de asignación, registro de respuestas y fecha de finalización.
- Registro de observaciones, cambio a revisada, consulta de trazabilidad y lectura de resultados para el psicólogo.

La aplicación no tenía operaciones de eliminación; no se añadieron para evitar inventar funcionalidad.

## Migración SQLite y datos existentes

La versión de esquema pasa de 2 a 3 mediante `ALTER TABLE aplicaciones ADD COLUMN estudiante_id INTEGER`. Se eliminó la recreación destructiva de tablas en `onUpgrade`; los registros e IDs existentes se conservan. Las aplicaciones previas quedan con `estudiante_id` nulo porque sus etiquetas no permiten identificar una cuenta real de manera segura. Siguen disponibles para el psicólogo, pero sus códigos no se pueden canjear hasta crear una nueva asignación vinculada a un estudiante.

## Responsabilidades propuestas para microservicios

1. **Usuarios y autenticación:** alta autorizada, inicio/cierre de sesión, perfiles, roles y emisión/renovación de credenciales.
2. **Materiales e instrumentos:** catálogo, detalle y operaciones de creación/modificación con control de autorización/licencias.
3. **Asignaciones y códigos:** asignar a un ID de estudiante, emitir/validar códigos y administrar disponibilidad y estados.
4. **Respuestas y resultados:** registrar respuestas, calcular o consultar resultados, observaciones profesionales y estados de revisión.

Estas son fronteras de responsabilidad, no servicios implementados ni contratos HTTP. El backend debe volver a aplicar autorización y propiedad de datos; la validación del cliente no sustituye controles del servidor.

## Pendiente antes de conectar el backend

- Definir contratos, endpoints, autenticación, permisos, formatos de error, paginación y política de compatibilidad con el equipo de backend.
- Proveer la URL por entorno mediante `psicoevaluaApiBaseUrl`; no hay una dirección por defecto.
- Crear DTO específicos y mapearlos a los modelos de dominio cuando se conozca el contrato.
- Implementar servicios Retrofit, fuentes remotas, repositorios remotos y una política de sincronización/migración de datos locales.
- Incorporar almacenamiento seguro y ciclo de vida de tokens/sesión si el mecanismo de autenticación lo requiere.
- Convertir las operaciones de repositorio a llamadas asíncronas antes de ejecutar solicitudes de red; la interfaz actual conserva operaciones síncronas para no alterar el funcionamiento SQLite existente.
- Decidir cómo migrar o archivar asignaciones antiguas no vinculadas sin inferir propietarios.
- Añadir pruebas de instrumentación para migración SQLite y pruebas de navegación en emulador.

## Archivos cambiados o añadidos

- Gradle: `app/build.gradle.kts`, `gradle/wrapper/gradle-wrapper.properties`; se generaron `gradlew`, `gradlew.bat` y `gradle/wrapper/gradle-wrapper.jar` para que el wrapper sea ejecutable.
- Datos: `app/src/main/java/cl/duoc/psicoevalua/data/DatabaseHelper.kt`, `DatosIniciales.kt`, `LocalPsicoEvaluaRepository.kt`, `data/remote/ApiResult.kt` y `RetrofitProvider.kt`.
- Dominio: `domain/model/Models.kt`, `domain/repository/PsicoEvaluaRepository.kt`, `RepositorioCanjeCodigo.kt`, `domain/usecase/CanjearCodigoEvaluacion.kt` y `CalcularPuntajeEvaluacion.kt`.
- Presentación: `ui/AppNav.kt`, `AuthScreens.kt`, `PsicologoScreens.kt`, `EstudianteScreens.kt`, `AplicacionesScreens.kt`, `Components.kt` y `GeneralScreens.kt`.
- Pruebas: `app/src/test/java/cl/duoc/psicoevalua/domain/usecase/CanjearCodigoEvaluacionTest.kt` y `CalcularPuntajeEvaluacionTest.kt`.

## Validación realizada

- `gradlew.bat :app:testDebugUnitTest :app:assembleDebug`: exitoso con Gradle 8.13 y JDK 21.
- Gradle 9.7.1 fallaba al aplicar AGP 8.13.2 porque el plugin usa una API interna retirada en Gradle 9.6; por eso el wrapper se fijó en 8.13, compatible y validado.
- Pruebas unitarias: 7 casos, 0 fallos; cubren canje por propietario/estado/disponibilidad y cálculo de puntaje.
- Prueba interactiva en el emulador Pixel 6: inicio de sesión de la cuenta inicial del psicólogo, panel y perfil; en «Nueva aplicación» se verificó el desplegable completo (1.º–8.º básico), se seleccionó 6.º básico, un estudiante registrado y «Cuestionario de Hábitos de Estudio», y se generó una asignación con código.
- Prueba interactiva de la cuenta inicial del estudiante: inicio de sesión, canje del código asignado, pantalla de instrucciones, cuestionario de 8 preguntas, envío de respuestas y confirmación «¡Respuestas enviadas!» / «Aplicación finalizada». Esto verifica el flujo feliz hasta el guardado y la pantalla de término.
- La navegación del estudiante mostró la pestaña Perfil, pero no se llegó a abrir ni verificar su contenido en esta sesión. Tampoco se verificó después del envío que la asignación aparezca como finalizada en las vistas de resultados/revisión del psicólogo, ni se probaron códigos inválidos o pertenecientes a otro estudiante.
- El emulador pasó a estado `offline` inmediatamente después de finalizar la actividad; reiniciar el transporte ADB no lo recuperó. Por eso se detuvo la prueba antes de volver al psicólogo. No se interpreta este problema del emulador como un fallo de la aplicación.
- La prueba interactiva utilizó registros locales precargados; no fue una instalación sobre una base de datos preexistente. La migración no destructiva de SQLite se verificó mediante código y compilación, no con una prueba instrumentada de migración.
