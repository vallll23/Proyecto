package cl.duoc.psicoevalua.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Base64
import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.EstadoAplicacion
import cl.duoc.psicoevalua.domain.model.EstadoInstrumento
import cl.duoc.psicoevalua.domain.model.Instrumento
import cl.duoc.psicoevalua.domain.model.RegistroTraza
import cl.duoc.psicoevalua.domain.model.ResultadoRegistro
import cl.duoc.psicoevalua.domain.model.Rol
import cl.duoc.psicoevalua.domain.model.Usuario
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, NOMBRE_DB, null, VERSION_DB) {

    companion object {
        const val NOMBRE_DB = "psicoevalua.db"
        const val VERSION_DB = 4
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
                observacion TEXT NOT NULL,
                estudiante_id INTEGER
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

        insertarUsuario(db, "Psicólogo", "psicologo@mpaz.cl", "Demo1234", Rol.PSICOLOGO)
        insertarUsuario(db, "Estudiante", "estudiante@mpaz.cl", "Demo1234", Rol.ESTUDIANTE)

        DatosIniciales.instrumentos.forEach { inst ->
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

        DatosIniciales.aplicaciones.forEachIndexed { idx, app ->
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
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE aplicaciones ADD COLUMN estudiante_id INTEGER")
        }
        if (oldVersion < 4) {
            db.execSQL("UPDATE usuarios SET nombre = 'Psicólogo' WHERE correo = 'psicologo@mpaz.cl' AND nombre = 'Psicólogo Demo'")
            db.execSQL("UPDATE usuarios SET nombre = 'Estudiante' WHERE correo = 'estudiante@mpaz.cl' AND nombre = 'Estudiante Demo'")
            db.execSQL("""
                UPDATE instrumentos
                SET nombre = 'Cuestionario de Bienestar Escolar',
                    tipo = 'Cuestionario educativo',
                    descripcion = 'Material de referencia sobre bienestar escolar. No cuenta con validación psicométrica y no debe usarse para conclusiones.'
                WHERE nombre = 'Inventario de Bienestar Escolar (Simulado)'
            """.trimIndent())
            db.execSQL("""
                UPDATE instrumentos
                SET nombre = 'Instrumento estandarizado protegido'
                WHERE nombre = 'Prueba Estandarizada Protegida (ejemplo)'
            """.trimIndent())
            db.execSQL("""
                UPDATE aplicaciones
                SET observacion = 'Observación pendiente de validación por el profesional responsable.'
                WHERE observacion = 'Observación ficticia de prueba: el estudiante se mostró atento durante la aplicación.'
            """.trimIndent())
        }
    }

    fun registrarUsuario(nombre: String, correo: String, clave: String): ResultadoRegistro {
        val correoNormalizado = correo.trim().lowercase(Locale.ROOT)
        val db = writableDatabase
        val existe = db.rawQuery("SELECT id FROM usuarios WHERE correo = ?", arrayOf(correoNormalizado)).use { it.moveToFirst() }
        if (existe) return ResultadoRegistro.Error("Ya existe una cuenta con ese correo.")
        val id = insertarUsuario(db, nombre, correoNormalizado, clave, Rol.ESTUDIANTE)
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

    fun obtenerEstudiantes(): List<Usuario> {
        val estudiantes = mutableListOf<Usuario>()
        readableDatabase.rawQuery(
            "SELECT id, nombre, correo, rol FROM usuarios WHERE rol = ? ORDER BY nombre",
            arrayOf(Rol.ESTUDIANTE.name)
        ).use { cursor ->
            while (cursor.moveToNext()) {
                estudiantes.add(
                    Usuario(
                        id = cursor.getLong(0),
                        nombre = cursor.getString(1),
                        correo = cursor.getString(2),
                        rol = Rol.valueOf(cursor.getString(3))
                    )
                )
            }
        }
        return estudiantes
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
        exigirPsicologo(correoPsicologo)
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
            check(nuevoId != -1L) { "No se pudo guardar el material." }
            registrarTraza(correoPsicologo, "Creación de material: ${inst.nombre}")
            nuevoId
        } else {
            val actualizados = writableDatabase.update("instrumentos", cv, "id = ?", arrayOf(inst.id.toString()))
            check(actualizados == 1) { "No se encontró el material que se intenta modificar." }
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

    fun crearAplicacion(
        estudianteId: Long,
        estudiante: String,
        curso: String,
        instrumentoId: Int,
        correoPsicologo: String
    ): Pair<Long, String> {
        exigirPsicologo(correoPsicologo)
        val esEstudiante = readableDatabase.rawQuery(
            "SELECT 1 FROM usuarios WHERE id = ? AND rol = ?",
            arrayOf(estudianteId.toString(), Rol.ESTUDIANTE.name)
        ).use { it.moveToFirst() }
        require(esEstudiante) { "La cuenta seleccionada no corresponde a un estudiante." }
        require(obtenerInstrumento(instrumentoId)?.estado == EstadoInstrumento.DISPONIBLE) {
            "El instrumento no está disponible para asignación."
        }

        val codigo = generarCodigoUnico()
        val cv = ContentValues().apply {
            put("codigo", codigo)
            put("estudiante", estudiante.trim())
            put("curso", curso.trim())
            put("instrumento_id", instrumentoId)
            put("estado", EstadoAplicacion.PENDIENTE.name)
            put("progreso", 0f)
            put("inicio", ahora())
            putNull("fin")
            put("respuestas", "")
            put("observacion", "")
            put("estudiante_id", estudianteId)
        }
        val id = writableDatabase.insert("aplicaciones", null, cv)
        check(id != -1L) { "No se pudo guardar la asignación de evaluación." }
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

    fun obtenerAplicacionEstudiante(id: Int, estudianteId: Long): Aplicacion? {
        return readableDatabase.rawQuery(
            "SELECT * FROM aplicaciones WHERE id = ? AND estudiante_id = ?",
            arrayOf(id.toString(), estudianteId.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) cursorAAplicacion(cursor) else null
        }
    }

    fun iniciarAplicacion(aplicacionId: Int, estudianteId: Long): Boolean {
        val valores = ContentValues().apply {
            put("estado", EstadoAplicacion.EN_DESARROLLO.name)
        }
        val actualizadas = writableDatabase.update(
            "aplicaciones",
            valores,
            "id = ? AND estudiante_id = ? AND estado IN (?, ?)",
            arrayOf(
                aplicacionId.toString(),
                estudianteId.toString(),
                EstadoAplicacion.PENDIENTE.name,
                EstadoAplicacion.EN_DESARROLLO.name
            )
        )
        return actualizadas == 1
    }

    fun registrarRespuestasAlumno(aplicacionId: Int, respuestas: List<Int>, estudianteId: Long): Boolean {
        val usuario = readableDatabase.rawQuery(
            "SELECT correo FROM usuarios WHERE id = ? AND rol = ?",
            arrayOf(estudianteId.toString(), Rol.ESTUDIANTE.name)
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            ?: return false
        val cv = ContentValues().apply {
            put("estado", EstadoAplicacion.FINALIZADA.name)
            put("progreso", 1f)
            put("fin", ahora())
            put("respuestas", respuestas.joinToString(","))
        }
        val actualizadas = writableDatabase.update(
            "aplicaciones",
            cv,
            "id = ? AND estudiante_id = ? AND estado = ?",
            arrayOf(aplicacionId.toString(), estudianteId.toString(), EstadoAplicacion.EN_DESARROLLO.name)
        )
        if (actualizadas == 1) {
            registrarTraza(usuario, "Cuestionario finalizado (Aplicación #$aplicacionId)")
        }
        return actualizadas == 1
    }

    fun guardarObservacion(aplicacionId: Int, observacion: String, marcarRevisada: Boolean, correoPsicologo: String) {
        exigirPsicologo(correoPsicologo)
        val cv = ContentValues().apply {
            put("observacion", observacion.trim())
            if (marcarRevisada) {
                put("estado", EstadoAplicacion.REVISADA.name)
            }
        }
        val actualizadas = writableDatabase.update("aplicaciones", cv, "id = ?", arrayOf(aplicacionId.toString()))
        check(actualizadas == 1) { "No se encontró la aplicación que se intenta modificar." }
        val accion = if (marcarRevisada) "Aplicación #$aplicacionId marcada como revisada" else "Observación guardada en aplicación #$aplicacionId"
        registrarTraza(correoPsicologo, accion)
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
            observacion = c.getString(10),
            estudianteId = if (c.isNull(11)) null else c.getLong(11)
        )
    }

    private fun exigirPsicologo(correo: String) {
        val autorizado = readableDatabase.rawQuery(
            "SELECT 1 FROM usuarios WHERE correo = ? AND rol = ?",
            arrayOf(correo.trim().lowercase(Locale.ROOT), Rol.PSICOLOGO.name)
        ).use { it.moveToFirst() }
        check(autorizado) { "La operación requiere una cuenta de psicólogo autorizada." }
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
        while (true) {
            val sufijo = (1..4).map { chars[random.nextInt(chars.length)] }.joinToString("")
            val codigo = "PSI-$sufijo"
            val existe = readableDatabase.rawQuery(
                "SELECT 1 FROM aplicaciones WHERE codigo = ?",
                arrayOf(codigo)
            ).use { it.moveToFirst() }
            if (!existe) return codigo
        }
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