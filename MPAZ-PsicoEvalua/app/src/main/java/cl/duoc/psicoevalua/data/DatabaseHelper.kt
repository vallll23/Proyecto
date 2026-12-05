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

class DatabaseHelper(context: Context, databaseName: String = NOMBRE_DB) :
    SQLiteOpenHelper(context, databaseName, null, VERSION_DB) {

    companion object {
        const val NOMBRE_DB = "psicoevalua.db"
        const val VERSION_DB = 3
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
                student_id INTEGER REFERENCES usuarios(id)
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
        if (oldVersion < 3 && newVersion >= 3) {
            val existeAplicaciones = db.rawQuery(
                "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = 'aplicaciones'",
                null
            ).use { it.moveToFirst() }
            check(existeAplicaciones) { "No se puede migrar: falta la tabla aplicaciones." }

            val tieneStudentId = db.rawQuery("PRAGMA table_info(aplicaciones)", null).use { cursor ->
                val nombre = cursor.getColumnIndexOrThrow("name")
                generateSequence { if (cursor.moveToNext()) cursor.getString(nombre) else null }
                    .any { it == "student_id" }
            }
            if (!tieneStudentId) {
                db.execSQL("ALTER TABLE aplicaciones ADD COLUMN student_id INTEGER REFERENCES usuarios(id)")
            }
        }
    }

    fun registrarEstudiante(nombre: String, correo: String, clave: String, curso: String = ""): ResultadoRegistro {
        val correoNormalizado = correo.trim().lowercase(Locale.ROOT)
        val db = writableDatabase
        val nombreGuardar = if (curso.isNotBlank() && !nombre.contains("(")) "${nombre.trim()} (${curso.trim()})" else nombre.trim()
        val correoParaGuardar = if (correoNormalizado == "estudiante@mpaz.cl") {
            "estudiante_${System.currentTimeMillis()}_${(100..999).random()}@mpaz.cl"
        } else {
            val existe = db.rawQuery("SELECT id FROM usuarios WHERE correo = ?", arrayOf(correoNormalizado)).use { it.moveToFirst() }
            if (existe) return ResultadoRegistro.Error("Ya existe una cuenta con ese correo.")
            correoNormalizado
        }
        val id = insertarUsuario(db, nombreGuardar, correoParaGuardar, clave, Rol.ESTUDIANTE)
        return if (id != -1L) ResultadoRegistro.Exito else ResultadoRegistro.Error("No se pudo crear la cuenta.")
    }

    fun autenticar(correo: String, clave: String): Usuario? {
        val correoNormalizado = correo.trim().lowercase(Locale.ROOT)
        val db = readableDatabase
        val esEstudianteGenerico = correoNormalizado == "estudiante@mpaz.cl" || correoNormalizado.startsWith("estudiante_")
        val sql = if (esEstudianteGenerico) {
            "SELECT id, nombre, correo, clave_hash, salt, rol FROM usuarios WHERE correo = 'estudiante@mpaz.cl' OR correo LIKE 'estudiante%@mpaz.cl' ORDER BY id DESC"
        } else {
            "SELECT id, nombre, correo, clave_hash, salt, rol FROM usuarios WHERE correo = ?"
        }
        val args = if (esEstudianteGenerico) null else arrayOf(correoNormalizado)
        
        return db.rawQuery(sql, args).use { cursor ->
            while (cursor.moveToNext()) {
                val hashGuardado = cursor.getString(3)
                val salt = cursor.getString(4)
                if (hashClave(clave, salt) == hashGuardado) {
                    val user = usuarioDesdeCursor(cursor)
                    registrarTraza(user.correo, "Inicio de sesión")
                    return@use user
                }
            }
            null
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

    fun obtenerEstudiantes(): List<Usuario> = obtenerUsuariosConRol(Rol.ESTUDIANTE)

    fun obtenerUsuario(id: Long): Usuario? =
        obtenerUsuario("SELECT id, nombre, correo, rol FROM usuarios WHERE id = ?", arrayOf(id.toString()))

    fun obtenerUsuarioPorCorreo(correo: String): Usuario? =
        obtenerUsuario(
            "SELECT id, nombre, correo, rol FROM usuarios WHERE correo = ?",
            arrayOf(correo.trim().lowercase(Locale.ROOT))
        )

    private fun obtenerUsuario(sql: String, args: Array<String>): Usuario? =
        readableDatabase.rawQuery(sql, args).use { cursor ->
            if (!cursor.moveToFirst()) null else usuarioDesdeCursor(cursor)
        }

    private fun obtenerUsuariosConRol(rol: Rol): List<Usuario> =
        readableDatabase.rawQuery(
            "SELECT id, nombre, correo, rol FROM usuarios WHERE rol = ? ORDER BY nombre COLLATE NOCASE",
            arrayOf(rol.name)
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(usuarioDesdeCursor(cursor))
            }
        }

    private fun usuarioDesdeCursor(cursor: android.database.Cursor): Usuario {
        val emailDb = cursor.getString(2)
        val emailDisplay = if (emailDb.startsWith("estudiante")) "estudiante@mpaz.cl" else emailDb
        return Usuario(
            id = cursor.getLong(0),
            nombre = cursor.getString(1),
            correo = emailDisplay,
            rol = Rol.valueOf(cursor.getString(3))
        )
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

    fun crearInstrumento(inst: Instrumento, correoPsicologo: String): Long {
        require(obtenerUsuarioPorCorreo(correoPsicologo)?.rol == Rol.PSICOLOGO) {
            "Solo una cuenta de psicólogo puede guardar materiales."
        }
        require(inst.id == 0) { "Un material nuevo no debe tener un identificador previo." }
        val nuevoId = writableDatabase.insert("instrumentos", null, valoresInstrumento(inst))
        check(nuevoId != -1L) { "No se pudo guardar el material." }
        registrarTraza(correoPsicologo, "Creación de material: ${inst.nombre}")
        return nuevoId
    }

    fun modificarInstrumento(inst: Instrumento, correoPsicologo: String): Long {
        require(obtenerUsuarioPorCorreo(correoPsicologo)?.rol == Rol.PSICOLOGO) {
            "Solo una cuenta de psicólogo puede guardar materiales."
        }
        require(inst.id > 0) { "Un material existente debe tener un identificador válido." }
        val filas = writableDatabase.update(
            "instrumentos",
            valoresInstrumento(inst),
            "id = ?",
            arrayOf(inst.id.toString())
        )
        check(filas > 0) { "No existe el material que se intentó modificar." }
        registrarTraza(correoPsicologo, "Modificación de material #${inst.id}: ${inst.nombre}")
        return inst.id.toLong()
    }

    private fun valoresInstrumento(inst: Instrumento) = ContentValues().apply {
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
        curso: String,
        instrumentoId: Int,
        correoPsicologo: String,
        codigoForzado: String? = null,
        idForzado: Int? = null,
        nombreEstudianteForzado: String? = null
    ): Pair<Long, String> {
        val estudianteObj = obtenerUsuario(estudianteId)
        val nombreEstudiante = nombreEstudianteForzado?.takeIf { it.isNotBlank() }
            ?: estudianteObj?.nombre?.takeIf { it.isNotBlank() }
            ?: "Estudiante"
        val codigo = codigoForzado?.trim()?.uppercase(Locale.ROOT) ?: generarCodigoUnico()
        val cv = ContentValues().apply {
            if (idForzado != null && idForzado > 0) {
                put("id", idForzado)
            }
            put("codigo", codigo)
            put("estudiante", nombreEstudiante)
            put("curso", curso.trim())
            put("instrumento_id", instrumentoId)
            put("estado", EstadoAplicacion.PENDIENTE.name)
            put("progreso", 0f)
            put("inicio", ahora())
            putNull("fin")
            put("respuestas", "")
            put("observacion", "")
            put("student_id", estudianteId)
        }
        val idInsertado = writableDatabase.insertWithOnConflict("aplicaciones", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        val finalId = if (idForzado != null && idForzado > 0) idForzado.toLong() else idInsertado
        if (finalId != -1L) {
            registrarTraza(correoPsicologo, "Asignación de evaluación #$finalId ($nombreEstudiante) · Código: $codigo")
        }
        return finalId to codigo
    }

    fun buscarAplicacionPorCodigo(codigo: String): Aplicacion? {
        val raw = codigo.trim().uppercase(Locale.ROOT)
        val codConPrefix = if (!raw.startsWith("PSI-")) "PSI-$raw" else raw
        return readableDatabase.rawQuery(
            "SELECT * FROM aplicaciones WHERE UPPER(codigo) = ? OR UPPER(codigo) = ? ORDER BY id DESC",
            arrayOf(raw, codConPrefix)
        ).use { c ->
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

    fun obtenerAplicacionDeEstudiante(id: Int, estudianteId: Long): Aplicacion? =
        readableDatabase.rawQuery(
            "SELECT * FROM aplicaciones WHERE id = ? AND student_id = ?",
            arrayOf(id.toString(), estudianteId.toString())
        ).use { c -> if (c.moveToFirst()) cursorAAplicacion(c) else null }

    fun iniciarAplicacion(aplicacionId: Int, estudianteId: Long): Boolean {
        val valores = ContentValues().apply {
            put("estado", EstadoAplicacion.EN_DESARROLLO.name)
            put("inicio", ahora())
        }
        val appActual = obtenerAplicacion(aplicacionId) ?: return false
        if (appActual.estado == EstadoAplicacion.EN_DESARROLLO) return true
        val filas = writableDatabase.update(
            "aplicaciones",
            valores,
            "id = ? OR codigo = ?",
            arrayOf(aplicacionId.toString(), appActual.codigo)
        )
        if (filas > 0) {
            registrarTraza("código:evaluación#$aplicacionId", "Evaluación iniciada (Aplicación #$aplicacionId)")
            return true
        }
        return false
    }

    fun registrarRespuestasAlumno(aplicacionId: Int, estudianteId: Long, respuestas: List<Int>): Boolean {
        val cv = ContentValues().apply {
            put("estado", EstadoAplicacion.FINALIZADA.name)
            put("progreso", 1f)
            put("fin", ahora())
            put("respuestas", respuestas.joinToString(","))
        }
        val appActual = obtenerAplicacion(aplicacionId) ?: return false
        if (appActual.estado == EstadoAplicacion.FINALIZADA || appActual.estado == EstadoAplicacion.REVISADA) return true
        val filas = writableDatabase.update(
            "aplicaciones",
            cv,
            "id = ? OR codigo = ?",
            arrayOf(aplicacionId.toString(), appActual.codigo)
        )
        if (filas > 0) {
            val nombreEst = appActual.estudiante.ifBlank { "Estudiante" }
            registrarTraza(nombreEst, "Respuestas registradas para la evaluación #${appActual.id} ($nombreEst)")
            return true
        }
        return false
    }

    fun guardarObservacion(
        aplicacionId: Int,
        observacion: String,
        marcarRevisada: Boolean,
        correoPsicologo: String
    ): Boolean {
        val psicologo = obtenerUsuarioPorCorreo(correoPsicologo)
        if (psicologo?.rol != Rol.PSICOLOGO) return false
        val cv = ContentValues().apply {
            put("observacion", observacion.trim())
            if (marcarRevisada) {
                put("estado", EstadoAplicacion.REVISADA.name)
            }
        }
        val actualizado = writableDatabase.update("aplicaciones", cv, "id = ?", arrayOf(aplicacionId.toString())) > 0
        if (!actualizado) return false
        val accion = if (marcarRevisada) "Aplicación #$aplicacionId marcada como revisada" else "Observación guardada en aplicación #$aplicacionId"
        registrarTraza(correoPsicologo, accion)
        return true
    }

    fun reasignarEstudiante(aplicacionId: Int, estudianteId: Long, psicologoId: Long): Boolean {
        val db = writableDatabase
        val psicologo = obtenerUsuario(psicologoId)
        val estudiante = obtenerUsuario(estudianteId)
        if (psicologo?.rol != Rol.PSICOLOGO || estudiante?.rol != Rol.ESTUDIANTE) return false

        val antiguaEtiqueta = obtenerAplicacion(aplicacionId)?.takeIf { it.studentId == null }?.estudiante
            ?: return false
        val valores = ContentValues().apply { put("student_id", estudiante.id) }
        val actualizado = db.update(
            "aplicaciones",
            valores,
            "id = ? AND student_id IS NULL",
            arrayOf(aplicacionId.toString())
        ) > 0
        if (actualizado) {
            registrarTraza(
                psicologo.correo,
                "Reasignación explícita de evaluación #$aplicacionId: '$antiguaEtiqueta' -> " +
                    "cuenta #${estudiante.id} (${estudiante.correo})"
            )
        }
        return actualizado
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
            studentId = c.getLong(c.getColumnIndexOrThrow("student_id"))
                .takeUnless { c.isNull(c.getColumnIndexOrThrow("student_id")) },
            codigo = c.getString(1)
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
        val sufijo = (1..8).map { chars[random.nextInt(chars.length)] }.joinToString("")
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