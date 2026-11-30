package cl.duoc.psicoevalua.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.psicoevalua.data.remote.ApiClient
import cl.duoc.psicoevalua.data.remote.InMemorySessionTokenStore
import cl.duoc.psicoevalua.data.remote.RemotePsicoEvaluaRepository
import cl.duoc.psicoevalua.domain.model.Rol
import java.util.UUID
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RemoteRepositoryIntegrationTest {
    @Test
    fun loginStoresBearerTokenAndLoadsMaterialsFromConfiguredApi() = runBlocking {
        val server = MockWebServer()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "remote-${UUID.randomUUID()}.db"
        val local = LocalPsicoEvaluaRepository(context, databaseName)
        val tokens = InMemorySessionTokenStore()
        server.start()
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """{"accessToken":"test-access-token","tokenType":"Bearer","expiresAt":"2026-11-29T12:00:00Z","user":{"id":31,"name":"Psicóloga","email":"psi@example.test","role":"PSYCHOLOGIST"}}"""
                )
        )
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """[{"id":5,"name":"Instrumento","type":"Escala","description":"Descripción","ageRange":"8-12","timeMinutes":20,"status":"DISPONIBLE","instructions":"Instrucciones","scale":["Nunca","Siempre"],"questions":["Pregunta"],"scoreable":true}]"""
                )
        )
        val repository = RemotePsicoEvaluaRepository(
            local = local,
            services = ApiClient.create(server.url("/").toString(), tokens),
            tokenStore = tokens
        )

        try {
            val user = repository.autenticar("psi@example.test", "not-a-real-password")
            val materials = repository.obtenerInstrumentos()
            val loginRequest = server.takeRequest()
            val materialsRequest = server.takeRequest()

            assertEquals(Rol.PSICOLOGO, user?.rol)
            assertEquals("test-access-token", tokens.currentAccessToken())
            assertEquals("/api/v1/auth/login", loginRequest.path)
            assertEquals("/api/v1/materials", materialsRequest.path)
            assertEquals("Bearer test-access-token", materialsRequest.getHeader("Authorization"))
            assertNotNull(materials.firstOrNull { it.id == 5 && it.nombre == "Instrumento" })
        } finally {
            repository.cerrarSesion()
            local.close()
            context.deleteDatabase(databaseName)
            server.shutdown()
        }
    }

    @Test
    fun fallsBackToLocalAuthenticationOnlyWhenRemoteNetworkIsUnavailable() = runBlocking {
        val server = MockWebServer()
        server.start()
        val baseUrl = server.url("/").toString()
        server.shutdown()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "offline-${UUID.randomUUID()}.db"
        val local = LocalPsicoEvaluaRepository(context, databaseName)
        val tokens = InMemorySessionTokenStore()
        val repository = RemotePsicoEvaluaRepository(
            local = local,
            services = ApiClient.create(baseUrl, tokens),
            tokenStore = tokens
        )

        try {
            val user = repository.autenticar("estudiante@mpaz.cl", "Demo1234")

            assertEquals(Rol.ESTUDIANTE, user?.rol)
            assertEquals(null, tokens.currentAccessToken())
        } finally {
            local.close()
            context.deleteDatabase(databaseName)
        }
    }
}
