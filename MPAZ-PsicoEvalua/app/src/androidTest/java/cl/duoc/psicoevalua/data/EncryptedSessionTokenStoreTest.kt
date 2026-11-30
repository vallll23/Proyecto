package cl.duoc.psicoevalua.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.psicoevalua.data.remote.EncryptedSessionTokenStore
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EncryptedSessionTokenStoreTest {
    @Test
    fun savesAndClearsTokenUsingDeviceKeyStore() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val suffix = UUID.randomUUID().toString()
        val store = EncryptedSessionTokenStore(
            context,
            preferencesName = "session-test-$suffix",
            keyAlias = "cl.duoc.psicoevalua.session-test.$suffix"
        )

        assertNull(store.currentAccessToken())
        store.saveAccessToken("opaque-test-access-token")
        assertEquals("opaque-test-access-token", store.currentAccessToken())
        store.clear()
        assertNull(store.currentAccessToken())
    }
}
