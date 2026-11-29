package cl.duoc.psicoevalua.domain.model

enum class Rol(val etiqueta: String) {
    PSICOLOGO("Psicólogo PIE"),
    ESTUDIANTE("Estudiante")
}

data class Usuario(
    val id: Long,
    val nombre: String,
    val correo: String,
    val rol: Rol
)

sealed class ResultadoRegistro {
    object Exito : ResultadoRegistro()
    data class Error(val mensaje: String) : ResultadoRegistro()
}

enum class EstadoInstrumento(val etiqueta: String) {
    DISPONIBLE("Disponible"),
    NO_DISPONIBLE("No disponible"),
    PENDIENTE("Pendiente de autorización")
}

enum class EstadoAplicacion(val etiqueta: String) {
    PENDIENTE("Pendiente"),
    EN_DESARROLLO("En desarrollo"),
    FINALIZADA("Finalizada"),
    REVISADA("Revisada")
}

data class Instrumento(
    val id: Int,
    val nombre: String,
    val tipo: String,
    val descripcion: String,
    val rangoEdad: String,
    val tiempoMin: Int,
    val estado: EstadoInstrumento,
    val instrucciones: String,
    val escala: List<String>,
    val preguntas: List<String>,
    val puntuable: Boolean
)

data class Aplicacion(
    val id: Int,
    val estudiante: String,
    val curso: String,
    val instrumentoId: Int,
    val estado: EstadoAplicacion,
    val progreso: Float,
    val inicio: String,
    val fin: String?,
    val respuestas: List<Int>,
    val observacion: String,
    val estudianteId: Long? = null,
    val instrumentoSnapshot: Instrumento? = null
)

data class RegistroTraza(
    val fechaHora: String,
    val usuario: String,
    val accion: String
)

sealed class ResultadoCanjeCodigo {
    data class Aceptado(val aplicacionId: Int) : ResultadoCanjeCodigo()
    object NoExiste : ResultadoCanjeCodigo()
    object NoCorrespondeAlEstudiante : ResultadoCanjeCodigo()
    object YaUtilizado : ResultadoCanjeCodigo()
    object InstrumentoNoDisponible : ResultadoCanjeCodigo()
}
