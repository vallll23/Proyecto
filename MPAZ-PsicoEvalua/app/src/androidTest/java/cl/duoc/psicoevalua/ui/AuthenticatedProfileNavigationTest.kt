package cl.duoc.psicoevalua.ui

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.duoc.psicoevalua.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AuthenticatedProfileNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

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
