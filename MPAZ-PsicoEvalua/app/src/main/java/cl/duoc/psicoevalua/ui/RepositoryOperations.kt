package cl.duoc.psicoevalua.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import cl.duoc.psicoevalua.domain.repository.RepositoryException
import kotlinx.coroutines.CancellationException

sealed interface RepositoryOperationResult<out T> {
    data class Success<T>(val value: T) : RepositoryOperationResult<T>
    data class Failure(val message: String) : RepositoryOperationResult<Nothing>
}

data class RepositoryLoad<T>(
    val value: T,
    val loading: Boolean,
    val error: String?
)

@Composable
fun <T> rememberRepositoryLoad(
    key: Any?,
    initialValue: T,
    load: suspend () -> T
): RepositoryLoad<T> {
    var value by remember(key) { mutableStateOf(initialValue) }
    var loading by remember(key) { mutableStateOf(true) }
    var error by remember(key) { mutableStateOf<String?>(null) }

    LaunchedEffect(key) {
        loading = true
        error = null
        when (val result = executeRepositoryOperation(load)) {
            is RepositoryOperationResult.Success -> value = result.value
            is RepositoryOperationResult.Failure -> error = result.message
        }
        loading = false
    }

    return RepositoryLoad(value, loading, error)
}

suspend fun <T> executeRepositoryOperation(
    operation: suspend () -> T
): RepositoryOperationResult<T> =
    try {
        RepositoryOperationResult.Success(operation())
    } catch (error: CancellationException) {
        throw error
    } catch (error: RepositoryException) {
        RepositoryOperationResult.Failure(error.message ?: "No se pudo completar la operación.")
    } catch (error: IllegalArgumentException) {
        RepositoryOperationResult.Failure(error.message ?: "Los datos ingresados no son válidos.")
    } catch (error: IllegalStateException) {
        RepositoryOperationResult.Failure(error.message ?: "No se pudo completar la operación.")
    }
