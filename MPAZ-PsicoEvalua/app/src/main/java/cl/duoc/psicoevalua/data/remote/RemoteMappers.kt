package cl.duoc.psicoevalua.data.remote

import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.EstadoAplicacion
import cl.duoc.psicoevalua.domain.model.EstadoInstrumento
import cl.duoc.psicoevalua.domain.model.Instrumento
import cl.duoc.psicoevalua.domain.model.Rol
import cl.duoc.psicoevalua.domain.model.Usuario
import cl.duoc.psicoevalua.domain.repository.RepositoryException

internal fun ProfileResponseDto.toDomain(): Usuario = Usuario(
    id = id,
    nombre = name,
    correo = email,
    rol = when (role) {
        "PSYCHOLOGIST" -> Rol.PSICOLOGO
        "STUDENT" -> Rol.ESTUDIANTE
        else -> throw RepositoryException("El servidor devolvió un rol de usuario desconocido.")
    }
)

internal fun InstrumentResponseDto.toDomain(): Instrumento = Instrumento(
    id = id.toLocalId("material"),
    nombre = name,
    tipo = type,
    descripcion = description,
    rangoEdad = ageRange,
    tiempoMin = timeMinutes,
    estado = when (status) {
        "DISPONIBLE" -> EstadoInstrumento.DISPONIBLE
        "NO_DISPONIBLE" -> EstadoInstrumento.NO_DISPONIBLE
        "PENDIENTE" -> EstadoInstrumento.PENDIENTE
        else -> throw RepositoryException("El servidor devolvió un estado de material desconocido.")
    },
    instrucciones = instructions,
    escala = scale,
    preguntas = questions,
    puntuable = scoreable
)

internal fun Instrumento.toRequestDto(): InstrumentRequestDto = InstrumentRequestDto(
    name = nombre,
    type = tipo,
    description = descripcion,
    ageRange = rangoEdad,
    timeMinutes = tiempoMin,
    status = estado.name,
    instructions = instrucciones,
    scale = escala,
    questions = preguntas,
    scoreable = puntuable
)

internal fun AssignmentResponseDto.toDomain(): Aplicacion = Aplicacion(
    id = id.toLocalId("evaluación"),
    estudiante = studentName,
    curso = course,
    instrumentoId = instrumentId.toLocalId("material"),
    estado = when (status) {
        "PENDIENTE" -> EstadoAplicacion.PENDIENTE
        "EN_DESARROLLO" -> EstadoAplicacion.EN_DESARROLLO
        "FINALIZADA" -> EstadoAplicacion.FINALIZADA
        "REVISADA" -> EstadoAplicacion.REVISADA
        else -> throw RepositoryException("El servidor devolvió un estado de evaluación desconocido.")
    },
    progreso = progress,
    inicio = startedAt,
    fin = finishedAt,
    respuestas = responses,
    observacion = observation,
    studentId = studentId,
    codigo = code
)

internal fun Long.toLocalId(kind: String): Int {
    if (this !in 1..Int.MAX_VALUE.toLong()) {
        throw RepositoryException("El identificador de $kind no es compatible con el almacenamiento local.")
    }
    return toInt()
}
