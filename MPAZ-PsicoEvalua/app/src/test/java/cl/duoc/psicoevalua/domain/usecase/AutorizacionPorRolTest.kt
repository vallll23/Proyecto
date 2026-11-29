package cl.duoc.psicoevalua.domain.usecase

import cl.duoc.psicoevalua.domain.model.Rol
import cl.duoc.psicoevalua.domain.model.Usuario
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutorizacionPorRolTest {
    @Test
    fun permitsOnlyTheAuthenticatedUsersRole() {
        val student = Usuario(1, "Estudiante", "student@example.test", Rol.ESTUDIANTE)
        val psychologist = Usuario(2, "Psicólogo", "psychologist@example.test", Rol.PSICOLOGO)

        assertTrue(AutorizacionPorRol.permite(student, Rol.ESTUDIANTE))
        assertFalse(AutorizacionPorRol.permite(student, Rol.PSICOLOGO))
        assertTrue(AutorizacionPorRol.permite(psychologist, Rol.PSICOLOGO))
        assertFalse(AutorizacionPorRol.permite(null, Rol.ESTUDIANTE))
    }
}
