# Existing Data Model

Source of truth for this inventory: `app/src/main/java/cl/duoc/psicoevalua/data/DatabaseHelper.kt`, domain models in `domain/model/Models.kt`.

## SQLite tables

### `usuarios`

- `id INTEGER PRIMARY KEY AUTOINCREMENT`
- `nombre TEXT NOT NULL`
- `correo TEXT NOT NULL UNIQUE`
- `clave_hash TEXT NOT NULL`
- `salt TEXT NOT NULL`
- `rol TEXT NOT NULL`
- `creado_en TEXT NOT NULL`
- Domain model: `Usuario(id, nombre, correo, rol)`. Credentials are intentionally not exposed in the domain model.

### `instrumentos`

- `id INTEGER PRIMARY KEY AUTOINCREMENT`
- `nombre`, `tipo`, `descripcion`, `rango_edad`, `instrucciones`: required text
- `tiempo_min INTEGER NOT NULL`
- `estado TEXT NOT NULL` (`DISPONIBLE`, `NO_DISPONIBLE`, `PENDIENTE`)
- `escala TEXT NOT NULL`: response options serialized with a delimiter
- `preguntas TEXT NOT NULL`: question text serialized with a delimiter
- `puntuable INTEGER NOT NULL`
- Domain model: `Instrumento` with ordered `escala` and `preguntas` lists.

### `aplicaciones`

- `id INTEGER PRIMARY KEY AUTOINCREMENT`
- `codigo TEXT NOT NULL UNIQUE`
- `estudiante TEXT NOT NULL` (display-name snapshot)
- `curso TEXT NOT NULL`
- `instrumento_id INTEGER NOT NULL`
- `estado TEXT NOT NULL` (`PENDIENTE`, `EN_DESARROLLO`, `FINALIZADA`, `REVISADA`)
- `progreso REAL NOT NULL`
- `inicio TEXT NOT NULL`; `fin TEXT` nullable
- `respuestas TEXT NOT NULL`: comma-separated option indices
- `observacion TEXT NOT NULL`
- `estudiante_id INTEGER` nullable, added by a later schema migration
- Domain model: `Aplicacion`; response values are indices into the instrument's ordered scale.

### `trazabilidad`

- `id INTEGER PRIMARY KEY AUTOINCREMENT`
- `fecha_hora TEXT NOT NULL`
- `usuario TEXT NOT NULL`
- `accion TEXT NOT NULL`
- Domain model: `RegistroTraza(fechaHora, usuario, accion)`.

## Relationships and integrity

- Application code looks up `instrumento_id` against `instrumentos.id` and `estudiante_id` against `usuarios.id`.
- The schema as created declares no SQL foreign-key constraints or cascade rules.
- Existing applications may have `estudiante_id = NULL`; display-name strings are not a safe basis for inferring an owner.
- Assignments do not persist a psychologist/creator ID. The responsible account is available in trace text, not as a relational owner field.
- Questions and response options are stored as serialized strings, not separate rows or immutable versions.
- No application-level transaction boundary was found around multi-step operations such as application creation plus trace insertion.

## Current key entities

1. `Usuario`: local account identity, email, role, and credential fields in SQLite.
2. `Instrumento`: material metadata, ordered questions/options, availability, and scoring flag.
3. `Aplicacion`: assignment, student/course/material association, state, response indices, and observation.
4. `RegistroTraza`: local event/audit history.
5. `ResultadoCanjeCodigo`: domain result variants for acceptance and the four local rejection reasons.

No persisted result entity exists; score is calculated from a completed application and its current instrument definition.
