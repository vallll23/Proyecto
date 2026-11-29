package cl.duoc.psicoevalua.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, NOMBRE_DB, null, VERSION_DB) {

    companion object {
        const val NOMBRE_DB = "psicoevalua.db"
        const val VERSION_DB = 2
        private const val SEP = "|||"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE usuarios (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nombre TEXT NOT NULL,
                correo TEXT NOT NULL UNIQUE,
                clave_hash TEXT NOT NULL,
                salt TEXT NOT NULL,
                rol TEXT NOT NULL,
                creado_en TEXT NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE instrumentos (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nombre TEXT NOT NULL,
                tipo TEXT NOT NULL,
                descripcion TEXT NOT NULL,
                rango_edad TEXT NOT NULL,
                tiempo_min INTEGER NOT NULL,
                estado TEXT NOT NULL,
                instrucciones TEXT NOT NULL,
                escala TEXT NOT NULL,
                preguntas TEXT NOT NULL,
                puntuable INTEGER NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE aplicaciones (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                codigo TEXT NOT NULL UNIQUE,
                estudiante TEXT NOT NULL,
                curso TEXT NOT NULL,
                instrumento_id INTEGER NOT NULL,
                estado TEXT NOT NULL,
                progreso REAL NOT NULL,
                inicio TEXT NOT NULL,
                fin TEXT,
                respuestas TEXT NOT NULL,
                observacion TEXT NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE trazabilidad (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                fecha_hora TEXT NOT NULL,
                usuario TEXT NOT NULL,
                accion TEXT NOT NULL
            )
        """.trimIndent())

        insertarUsuario(db, "Psicólogo Demo", "psicologo@mpaz.cl", "Demo1234", Rol.PSICOLOGO)
        insertarUsuario(db, "Estudiante Demo", "estudiante@mpaz.cl", "Demo1234", Rol.ESTUDIANTE)

        DatosDemo.instrumentos.forEach { inst ->
            val cv = ContentValues().apply {
                put("nombre", inst.nombre)
                put("tipo", inst.tipo)
                put("descripcion", inst.descripcion)
                put("rango_edad", inst.rangoEdad)
                put("tiempo_min", inst.tiempoMin)
                put("estado", inst.estado.name)
                put("instrucciones", inst.instrucciones)
                put("escala", inst.escala.joinToString(SEP))
                put("preguntas", inst.preguntas.joinToString(SEP))
                put("puntuable", if (inst.puntuable) 1 else 0)
            }
            db.insert("instrumentos", null, cv)
        }

        DatosDemo.aplicaciones.forEachIndexed { idx, app ->
            val cv = ContentValues().apply {
                put("codigo", "PSI-100${idx + 1}")
                put("estudiante", app.estudiante)
                put("curso", app.curso)
                put("instrumento_id", app.instrumentoId)
                put("estado", app.estado.name)
                put("progreso", app.progreso)
                put("inicio", app.inicio)
                put("fin", app.fin)
                put("respuestas", app.respuestas.joinToString(","))
                put("observacion", app.observacion)
            }
            db.insert("aplicaciones", null, cv)
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS usuarios")
        db.execSQL("DROP TABLE IF EXISTS instrumentos")
        db.execSQL("DROP TABLE IF EXISTS aplicaciones")
        db.execSQL("DROP TABLE IF EXISTS trazabilidad")
        onCreate(db)
    }

    fun registrarUsuario(nombre: String, correo: String, clave: String, rol: Rol): ResultadoRegistro {
        val correoNormalizado = correo.trim().lowercase(Locale.ROOT)
        val db = writableDatabase
        val existe = db.rawQuery("SELECT id FROM usuarios WHERE correo = ?", arrayOf(correoNormalizado)).use { it.moveToFirst() }
        if (existe) return ResultadoRegistro.Error("Ya existe una cuenta con ese correo.")
        val id = insertarUsuario(db, nombre, correoNormalizado, clave, rol)
        return if (id != -1L) ResultadoRegistro.Exito else ResultadoRegistro.Error("No se pudo crear la cuenta.")
    }

    fun autenticar(correo: String, clave: String): Usuario? {
        val correoNormalizado = correo.trim().lowercase(Locale.ROOT)
        return readableDatabase.rawQuery(
            "SELECT id, nombre, correo, clave_hash, salt, rol FROM usuarios WHERE correo = ?",
            arrayOf(correoNormalizado)
        ).use { cursor ->
            if (!cursor.moveToFirst()) null
            else if (hashClave(clave, cursor.getString(4)) == cursor.getString(3)) {
                registrarTraza(correoNormalizado, "Inicio de sesión")
                Usuario(cursor.getLong(0), cursor.getString(1), cursor.getString(2), Rol.valueOf(cursor.getString(5)))
            } else null
        }
    }

    private fun insertarUsuario(db: SQLiteDatabase, nombre: String, correo: String, clave: String, rol: Rol): Long {
        val salt = generarSalt()
        val valores = ContentValues().apply {
            put("nombre", nombre.trim())
            put("correo", correo.trim().lowercase(Locale.ROOT))
            put("clave_hash", hashClave(clave, salt))
            put("salt", salt)
            put("rol", rol.name)
            put("creado_en", ahora())
        }
        return db.insert("usuarios", null, valores)
    }

    fun obtenerInstrumentos(): List<Instrumento> {
        val lista = mutableListOf<Instrumento>()
        readableDatabase.rawQuery("SELECT * FROM instrumentos ORDER BY id ASC", null).use { c ->
            while (c.moveToNext()) {
                lista.add(cursorAInstrumento(c))
            }
        }
        return lista
    }

    fun obtenerInstrumento(id: Int): Instrumento? {
        return readableDatabase.rawQuery("SELECT * FROM instrumentos WHERE id = ?", arrayOf(id.toString())).use { c ->
            if (c.moveToFirst()) cursorAInstrumento(c) else null
        }
    }

    fun guardarInstrumento(inst: Instrumento, correoPsicologo: String): Long {
        val cv = ContentValues().apply {
            put("nombre", inst.nombre.trim())
            put("tipo", inst.tipo.trim())
            put("descripcion", inst.descripcion.trim())
            put("rango_edad", inst.rangoEdad.trim())
            put("tiempo_min", inst.tiempoMin)
            put("estado", inst.estado.name)
            put("instrucciones", inst.instrucciones.trim())
            put("escala", inst.escala.joinToString(SEP))
            put("preguntas", inst.preguntas.joinToString(SEP))
            put("puntuable", if (inst.puntuable) 1 else 0)
        }
        return if (inst.id == 0) {
            val nuevoId = writableDatabase.insert("instrumentos", null, cv)
            registrarTraza(correoPsicologo, "Creación de material: ${inst.nombre}")
            nuevoId
        } else {
            writableDatabase.update("instrumentos", cv, "id = ?", arrayOf(inst.id.toString()))
            registrarTraza(correoPsicologo, "Modificación de material #${inst.id}: ${inst.nombre}")
            inst.id.toLong()
        }
    }

    private fun cursorAInstrumento(c: android.database.Cursor): Instrumento {
        val escalaStr = c.getString(8)
        val pregStr = c.getString(9)
        return Instrumento(
            id = c.getInt(0),
            nombre = c.getString(1),
            tipo = c.getString(2),
            descripcion = c.getString(3),
            rangoEdad = c.getString(4),
            tiempoMin = c.getInt(5),
            estado = EstadoInstrumento.valueOf(c.getString(6)),
            instrucciones = c.getString(7),
            escala = if (escalaStr.isBlank()) emptyList() else escalaStr.split(SEP),
            preguntas = if (pregStr.isBlank()) emptyList() else pregStr.split(SEP),
            puntuable = c.getInt(10) == 1
        )
    }

    fun crearAplicacion(estudiante: String, curso: String, instrumentoId: Int, correoPsicologo: String): Pair<Long, String> {
        val codigo = generarCodigoUnico()
        val cv = ContentValues().apply {
            put("codigo", codigo)
            put("estudiante", estudiante.trim().uppercase())
            put("curso", curso.trim())
            put("instrumento_id", instrumentoId)
            put("estado", EstadoAplicacion.PENDIENTE.name)
            put("progreso", 0f)
            put("inicio", ahora())
            putNull("fin")
            put("respuestas", "")
            put("observacion", "")
        }
        val id = writableDatabase.insert("aplicaciones", null, cv)
        registrarTraza(correoPsicologo, "Asignación de evaluación #$id ($estudiante) · Código: $codigo")
        return id to codigo
    }

    fun buscarAplicacionPorCodigo(codigo: String): Aplicacion? {
        val codLimpio = codigo.trim().uppercase()
        return readableDatabase.rawQuery("SELECT * FROM aplicaciones WHERE codigo = ?", arrayOf(codLimpio)).use { c ->
            if (c.moveToFirst()) cursorAAplicacion(c) else null
        }
    }

    fun obtenerAplicaciones(): List<Aplicacion> {
        val lista = mutableListOf<Aplicacion>()
        readableDatabase.rawQuery("SELECT * FROM aplicaciones ORDER BY id DESC", null).use { c ->
            while (c.moveToNext()) {
                lista.add(cursorAAplicacion(c))
            }
        }
        return lista
    }

    fun obtenerAplicacion(id: Int): Aplicacion? {
        return readableDatabase.rawQuery("SELECT * FROM aplicaciones WHERE id = ?", arrayOf(id.toString())).use { c ->
            if (c.moveToFirst()) cursorAAplicacion(c) else null
        }
    }

    fun registrarRespuestasAlumno(aplicacionId: Int, respuestas: List<Int>, estudianteNombre: String) {
        val cv = ContentValues().apply {
            put("estado", EstadoAplicacion.FINALIZADA.name)
            put("progreso", 1f)
            put("fin", ahora())
            put("respuestas", respuestas.joinToString(","))
        }
        writableDatabase.update("aplicaciones", cv, "id = ?", arrayOf(aplicacionId.toString()))
        registrarTraza(estudianteNombre, "Cuestionario finalizado (Aplicación #$aplicacionId)")
    }

    fun guardarObservacion(aplicacionId: Int, observacion: String, marcarRevisada: Boolean, correoPsicologo: String) {
        val cv = ContentValues().apply {
            put("observacion", observacion.trim())
            if (marcarRevisada) {
                put("estado", EstadoAplicacion.REVISADA.name)
            }
        }
        writableDatabase.update("aplicaciones", cv, "id = ?", arrayOf(aplicacionId.toString()))
        val accion = if (marcarRevisada) "Aplicación #$aplicacionId marcada como revisada" else "Observación guardada en aplicación #$aplicacionId"
        registrarTraza(correoPsicologo, accion)
    }

    fun calcularPuntaje(app: Aplicacion): Int? {
        val inst = obtenerInstrumento(app.instrumentoId) ?: return null
        val terminada = app.estado == EstadoAplicacion.FINALIZADA || app.estado == EstadoAplicacion.REVISADA
        if (!inst.puntuable || !terminada || app.respuestas.isEmpty()) return null
        return app.respuestas.sumOf { it + 1 }
    }

    private fun cursorAAplicacion(c: android.database.Cursor): Aplicacion {
        val respStr = c.getString(9)
        val respList = if (respStr.isBlank()) emptyList() else respStr.split(",").mapNotNull { it.toIntOrNull() }
        return Aplicacion(
            id = c.getInt(0),
            estudiante = c.getString(2),
            curso = c.getString(3),
            instrumentoId = c.getInt(4),
            estado = EstadoAplicacion.valueOf(c.getString(5)),
            progreso = c.getFloat(6),
            inicio = c.getString(7),
            fin = c.getString(8),
            respuestas = respList,
            observacion = c.getString(10)
        )
    }

    fun registrarTraza(usuario: String, accion: String) {
        val cv = ContentValues().apply {
            put("fecha_hora", ahora())
            put("usuario", usuario)
            put("accion", accion)
        }
        writableDatabase.insert("trazabilidad", null, cv)
    }

    fun obtenerTrazabilidad(): List<RegistroTraza> {
        val lista = mutableListOf<RegistroTraza>()
        readableDatabase.rawQuery("SELECT fecha_hora, usuario, accion FROM trazabilidad ORDER BY id DESC", null).use { c ->
            while (c.moveToNext()) {
                lista.add(RegistroTraza(c.getString(0), c.getString(1), c.getString(2)))
            }
        }
        return lista
    }

    private fun generarCodigoUnico(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        val sufijo = (1..4).map { chars[random.nextInt(chars.length)] }.joinToString("")
        return "PSI-$sufijo"
    }

    private fun ahora(): String = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.getDefault()).format(Date())

    private fun generarSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun hashClave(clave: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest((salt + clave).toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}