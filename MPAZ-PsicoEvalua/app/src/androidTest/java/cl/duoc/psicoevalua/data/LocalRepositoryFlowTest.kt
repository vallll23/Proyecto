package cl.duoc.psicoevalua.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.psicoevalua.domain.model.EstadoAplicacion
import cl.duoc.psicoevalua.domain.model.EstadoInstrumento
import cl.duoc.psicoevalua.domain.model.Instrumento
import cl.duoc.psicoevalua.domain.model.ResultadoCanjeCodigo
import cl.duoc.psicoevalua.domain.model.ResultadoRegistro
import cl.duoc.psicoevalua.domain.usecase.CanjearCodigoEvaluacion
import cl.duoc.psicoevalua.domain.usecase.IniciarEvaluacionEstudiante
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalRepositoryFlowTest {
    @Test
    fun localAccountsMaterialsAssignmentsResponsesAndReviewRemainAvailable() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "flows-${UUID.randomUUID()}.db"
        val repository = LocalPsicoEvaluaRepository(context, databaseName)

        try {
            val psychologist = repository.autenticar("psicologo@mpaz.cl", "Demo1234")
            val originalStudent = repository.autenticar("estudiante@mpaz.cl", "Demo1234")
            assertNotNull(psychologist)
            assertNotNull(originalStudent)
            psychologist!!
            originalStudent!!

            assertTrue(
                repository.registrarEstudiante("Estudiante Prueba", "prueba@example.test", "Clave123") is
                    ResultadoRegistro.Exito
            )
            val student = repository.autenticar("prueba@example.test", "Clave123")
            assertNotNull(student)
            student!!
            assertEquals(cl.duoc.psicoevalua.domain.model.Rol.ESTUDIANTE, student.rol)

            val createdMaterialId = repository.crearInstrumento(
                Instrumento(
                    id = 0,
                    nombre = "Material de prueba",
                    tipo = "Cuestionario educativo",
                    descripcion = "Prueba local",
                    rangoEdad = "5.º básico",
                    tiempoMin = 8,
                    estado = EstadoInstrumento.DISPONIBLE,
                    instrucciones = "Responde cada pregunta.",
                    escala = listOf("No", "Sí"),
                    preguntas = listOf("Pregunta de prueba"),
                    puntuable = true
                ),
                psychologist.correo
            )
            val material = repository.obtenerInstrumento(createdMaterialId.toInt())
            assertEquals(listOf("Pregunta de prueba"), material?.preguntas)
            assertEquals(listOf("No", "Sí"), material?.escala)
            repository.modificarInstrumento(material!!.copy(descripcion = "Descripción modificada"), psychologist.correo)
            assertEquals(
                "Descripción modificada",
                repository.obtenerInstrumento(createdMaterialId.toInt())?.descripcion
            )

            val (assignmentId, code) = repository.crearAplicacion(
                estudiante = student,
                curso = "5.º A",
                instrumentoId = createdMaterialId.toInt(),
                correoPsicologo = psychologist.correo
            )
            val redeem = CanjearCodigoEvaluacion(repository)
            assertEquals(
                ResultadoCanjeCodigo.Aceptado(assignmentId.toInt()),
                redeem(code, student.id)
            )
            assertEquals(
                ResultadoCanjeCodigo.NoPerteneceAlEstudiante,
                redeem(code, originalStudent.id)
            )
            val start = IniciarEvaluacionEstudiante(repository)
            assertFalse(start(assignmentId.toInt(), originalStudent.id))
            assertEquals(
                EstadoAplicacion.PENDIENTE,
                repository.obtenerAplicacion(assignmentId.toInt())?.estado
            )
            assertTrue(start(assignmentId.toInt(), student.id))
            assertEquals(
                EstadoAplicacion.EN_DESARROLLO,
                repository.obtenerAplicacion(assignmentId.toInt())?.estado
            )
            assertTrue(start(assignmentId.toInt(), student.id))
            assertNull(repository.obtenerAplicacionDeEstudiante(assignmentId.toInt(), originalStudent.id))
            assertFalse(
                repository.registrarRespuestasAlumno(
                    assignmentId.toInt(),
                    originalStudent.id,
                    listOf(1)
                )
            )
            assertTrue(
                repository.registrarRespuestasAlumno(
                    assignmentId.toInt(),
                    student.id,
                    listOf(1)
                )
            )

            val completed = repository.obtenerAplicacion(assignmentId.toInt())
            assertEquals(EstadoAplicacion.FINALIZADA, completed?.estado)
            assertEquals(listOf(1), completed?.respuestas)
            assertTrue(
                repository.guardarObservacion(
                    assignmentId.toInt(),
                    "Revisión local",
                    marcarRevisada = true,
                    psychologist.correo
                )
            )
            assertEquals(EstadoAplicacion.REVISADA, repository.obtenerAplicacion(assignmentId.toInt())?.estado)

            val legacy = repository.buscarAplicacionPorCodigo("PSI-1004")
            assertNotNull(legacy)
            legacy!!
            assertNull(legacy.studentId)
            assertEquals(
                ResultadoCanjeCodigo.SinEstudianteAsignado,
                redeem("PSI-1004", student.id)
            )
            assertTrue(repository.reasignarEstudiante(legacy.id, student.id, psychologist.id))
            val linkedLegacy = repository.obtenerAplicacion(legacy.id)
            assertEquals(legacy.estudiante, linkedLegacy?.estudiante)
            assertEquals(student.id, linkedLegacy?.studentId)
            assertEquals(
                ResultadoCanjeCodigo.Aceptado(legacy.id),
                redeem("PSI-1004", student.id)
            )
            assertTrue(
                repository.obtenerTrazabilidad().any {
                    it.usuario == psychologist.correo &&
                        it.accion.contains("Reasignación explícita de evaluación #${legacy.id}")
                }
            )
        } finally {
            repository.close()
            context.deleteDatabase(databaseName)
        }
    }
}
