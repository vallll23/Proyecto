package cl.duoc.psicoevalua

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import cl.duoc.psicoevalua.ui.AppNav
import cl.duoc.psicoevalua.ui.theme.PsicoEvaluaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preferencias = getSharedPreferences("psicoevalua", MODE_PRIVATE)
        setContent {
            var modoOscuro by rememberSaveable {
                mutableStateOf(preferencias.getBoolean("modo_oscuro", false))
            }
            val alternarTema: () -> Unit = {
                modoOscuro = !modoOscuro
                preferencias.edit().putBoolean("modo_oscuro", modoOscuro).apply()
            }
            PsicoEvaluaTheme(
                modoOscuro = modoOscuro,
                alternarTema = alternarTema
            ) {
                AppNav()
            }
        }
    }
}
