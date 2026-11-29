package cl.duoc.psicoevalua.data

import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseMigrationTest {
    @Test
    fun addsNullableStudentIdWithoutChangingExistingRows() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "migration-${UUID.randomUUID()}.db"
        val file = context.getDatabasePath(databaseName)
        file.parentFile?.mkdirs()

        val legacy = SQLiteDatabase.openOrCreateDatabase(file, null)
        legacy.execSQL(
            """CREATE TABLE usuarios (
                id INTEGER PRIMARY KEY, nombre TEXT NOT NULL, correo TEXT NOT NULL,
                clave_hash TEXT NOT NULL, salt TEXT NOT NULL, rol TEXT NOT NULL, creado_en TEXT NOT NULL
            )"""
        )
        legacy.execSQL(
            "INSERT INTO usuarios VALUES (42, 'Estudiante', 'student@example.test', 'hash-existente', 'salt-existente', 'ESTUDIANTE', 'fecha')"
        )
        legacy.execSQL(
            """CREATE TABLE instrumentos (
                id INTEGER PRIMARY KEY, nombre TEXT, tipo TEXT, descripcion TEXT, rango_edad TEXT,
                tiempo_min INTEGER, estado TEXT, instrucciones TEXT, escala TEXT, preguntas TEXT, puntuable INTEGER
            )"""
        )
        legacy.execSQL(
            "INSERT INTO instrumentos VALUES (3, 'Material', 'Tipo', 'Descripción', '5-8', 10, 'DISPONIBLE', 'Instrucciones', 'A|||B', 'Pregunta', 1)"
        )
        legacy.execSQL(
            """CREATE TABLE aplicaciones (
                id INTEGER PRIMARY KEY, codigo TEXT NOT NULL UNIQUE, estudiante TEXT NOT NULL,
                curso TEXT NOT NULL, instrumento_id INTEGER NOT NULL, estado TEXT NOT NULL,
                progreso REAL NOT NULL, inicio TEXT NOT NULL, fin TEXT, respuestas TEXT NOT NULL,
                observacion TEXT NOT NULL
            )"""
        )
        legacy.execSQL(
            "INSERT INTO aplicaciones VALUES (9, 'PSI-HIST', 'EST-001', '5A', 3, 'FINALIZADA', 1, 'inicio', 'fin', '1,0', 'observación histórica')"
        )
        legacy.execSQL(
            "CREATE TABLE trazabilidad (id INTEGER PRIMARY KEY, fecha_hora TEXT, usuario TEXT, accion TEXT)"
        )
        legacy.execSQL("INSERT INTO trazabilidad VALUES (5, 'fecha', 'psicologo@example.test', 'evento existente')")
        legacy.version = 2
        legacy.close()

        val upgraded = DatabaseHelper(context, databaseName)
        try {
            val database = upgraded.readableDatabase
            database.rawQuery(
                "SELECT student_id, estudiante, respuestas, observacion FROM aplicaciones WHERE id = 9",
                null
            ).use { cursor ->
                cursor.moveToFirst()
                assertNull(cursor.getString(0))
                assertEquals("EST-001", cursor.getString(1))
                assertEquals("1,0", cursor.getString(2))
                assertEquals("observación histórica", cursor.getString(3))
            }
            database.rawQuery("SELECT clave_hash, salt FROM usuarios WHERE id = 42", null).use { cursor ->
                cursor.moveToFirst()
                assertEquals("hash-existente", cursor.getString(0))
                assertEquals("salt-existente", cursor.getString(1))
            }
            database.rawQuery("SELECT preguntas FROM instrumentos WHERE id = 3", null).use { cursor ->
                cursor.moveToFirst()
                assertEquals("Pregunta", cursor.getString(0))
            }
            database.rawQuery("SELECT accion FROM trazabilidad WHERE id = 5", null).use { cursor ->
                cursor.moveToFirst()
                assertEquals("evento existente", cursor.getString(0))
            }
        } finally {
            upgraded.close()
            context.deleteDatabase(databaseName)
        }
    }
}
