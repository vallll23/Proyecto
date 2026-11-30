package cl.duoc.psicoevalua.ui

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.psicoevalua.data.LocalPsicoEvaluaRepository
import cl.duoc.psicoevalua.ui.theme.PsicoEvaluaTheme
import java.util.UUID
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AuthenticatedProfileNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var repository: LocalPsicoEvaluaRepository
    private lateinit var databaseName: String

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        databaseName = "profile-${UUID.randomUUID()}.db"
        repository = LocalPsicoEvaluaRepository(context, databaseName)
        composeRule.setContent {
            PsicoEvaluaTheme {
                AppNav(repositoryOverride = repository)
            }
        }
    }

    @After
    fun tearDown() {
        repository.close()
        InstrumentationRegistry.getInstrumentation().targetContext.deleteDatabase(databaseName)
    }

    @Test
    fun studentCanOpenOwnProfileAndLogoutClearsPrivateBackStack() {
        signIn("estudiante@mpaz.cl", "Demo1234")
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Ingreso del estudiante").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Perfil").performClick()
        composeRule.onNodeWithText("Mi perfil").assertExists()
        composeRule.onNodeWithText("estudiante@mpaz.cl").assertExists()
        logoutAndVerifyLogin()
        composeRule.onNodeWithText("Mi perfil").assertDoesNotExist()
    }

    @Test
    fun psychologistCanOpenOwnProfileAndLogoutClearsPrivateBackStack() {
        signIn("psicologo@mpaz.cl", "Demo1234")
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Panel del psicólogo").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Perfil").performClick()
        composeRule.onNodeWithText("Mi perfil").assertExists()
        composeRule.onNodeWithText("psicologo@mpaz.cl").assertExists()
        logoutAndVerifyLogin()
        composeRule.onNodeWithText("Mi perfil").assertDoesNotExist()
    }

    private fun signIn(email: String, password: String) {
        composeRule.waitUntil(15_000) {
            composeRule.onAllNodesWithText("Iniciar sesión").fetchSemanticsNodes().isNotEmpty()
        }
        val fields = composeRule.onAllNodes(hasSetTextAction())
        fields[0].performTextInput(email)
        fields[1].performTextInput(password)
        composeRule.onNodeWithText("Ingresar").performClick()
    }

    private fun logoutAndVerifyLogin() {
        composeRule.onNodeWithText("Cerrar sesión").performClick()
        composeRule.onNodeWithText("¿Quieres salir de tu cuenta?").assertExists()
        composeRule.onNodeWithText("Salir").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Iniciar sesión").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
