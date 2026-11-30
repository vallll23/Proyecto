package cl.duoc.psicoevalua.migration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SqliteToH2ImporterTest {
    @TempDir
    Path temporaryDirectory;

    private Path sqliteCopy;
    private String materialsUrl;
    private String evaluationUrl;

    @BeforeEach
    void setUp() throws Exception {
        Path sourceDirectory = temporaryDirectory.resolve("source");
        Path h2Directory = temporaryDirectory.resolve("h2");
        java.nio.file.Files.createDirectories(sourceDirectory);
        java.nio.file.Files.createDirectories(h2Directory);
        sqliteCopy = sourceDirectory.resolve("psicoevalua-migration-copy.db");
        createSqliteCopy();
        materialsUrl = "jdbc:h2:file:" + h2Directory.resolve("materials-db").toString().replace('\\', '/');
        evaluationUrl = "jdbc:h2:file:" + h2Directory.resolve("evaluation-db").toString().replace('\\', '/');
        createMaterialsSchema();
        try (Connection connection = connect(evaluationUrl)) {
            connection.createStatement().close();
        }
    }

    @Test
    void dryRunReportsCountsWithoutCreatingArchiveTablesOrChangingH2() throws Exception {
        var result = new SqliteToH2Importer().run(options(
                false, SqliteToH2Importer.HistoricalMode.ARCHIVE));

        assertEquals(1, result.source().users());
        assertEquals(1, result.source().instruments());
        assertEquals(1, result.source().applications());
        assertEquals(1, result.source().traces());
        assertEquals(1, result.instrumentsInserted());
        assertEquals(1, result.applicationsArchived());
        assertEquals(1, result.tracesArchived());
        assertEquals(result.before(), result.after());
        assertEquals(0, count(materialsUrl, "instruments"));
        assertFalse(tableExists(evaluationUrl, "LEGACY_ASSIGNMENT_ARCHIVE"));
    }

    @Test
    void applyingTwiceIsIdempotentAndLeavesHistoricalStudentUnassigned() throws Exception {
        var importer = new SqliteToH2Importer();
        var first = importer.run(options(true, SqliteToH2Importer.HistoricalMode.ARCHIVE));
        var second = importer.run(options(true, SqliteToH2Importer.HistoricalMode.ARCHIVE));

        assertEquals(1, first.instrumentsInserted());
        assertEquals(1, first.applicationsArchived());
        assertEquals(1, first.tracesArchived());
        assertEquals(0, second.instrumentsInserted());
        assertEquals(0, second.applicationsArchived());
        assertEquals(0, second.tracesArchived());
        assertEquals(1, count(materialsUrl, "instruments"));
        assertEquals(1, count(evaluationUrl, "legacy_assignment_archive"));
        assertEquals(1, count(evaluationUrl, "legacy_traceability_archive"));
        try (Connection connection = connect(evaluationUrl);
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(
                     "SELECT student_id, psychologist_id FROM legacy_assignment_archive WHERE source_id = 1")) {
            rows.next();
            assertNull(rows.getObject("student_id"));
            assertNull(rows.getObject("psychologist_id"));
        }
    }

    @Test
    void applyRejectsUndecidedHistoricalRecordsBeforeWriting() throws Exception {
        var importer = new SqliteToH2Importer();

        assertThrows(IllegalArgumentException.class,
                () -> importer.run(options(true, SqliteToH2Importer.HistoricalMode.UNDECIDED)));
        assertEquals(0, count(materialsUrl, "instruments"));
        assertFalse(tableExists(evaluationUrl, "LEGACY_TRACEABILITY_ARCHIVE"));
    }

    @Test
    void opensH2WithSaAndEmptyPasswordWhenEnvironmentCredentialsAreAbsent() throws Exception {
        try (Connection connection = new SqliteToH2Importer().openH2(materialsUrl, null, null)) {
            assertEquals("SA", connection.getMetaData().getUserName());
        }
    }

    private SqliteToH2Importer.Options options(
            boolean apply, SqliteToH2Importer.HistoricalMode mode) {
        return new SqliteToH2Importer.Options(
                sqliteCopy,
                materialsUrl,
                evaluationUrl,
                temporaryDirectory.resolve("h2").resolve("backups"),
                mode,
                apply);
    }

    private void createSqliteCopy() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + sqliteCopy);
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE usuarios (id INTEGER PRIMARY KEY, nombre TEXT, correo TEXT)");
            statement.execute("INSERT INTO usuarios VALUES (1, 'Demo', 'demo@example.test')");
            statement.execute("""
                    CREATE TABLE instrumentos (
                        id INTEGER PRIMARY KEY, nombre TEXT, tipo TEXT, descripcion TEXT, rango_edad TEXT,
                        tiempo_min INTEGER, estado TEXT, instrucciones TEXT, escala TEXT, preguntas TEXT,
                        puntuable INTEGER
                    )
                    """);
            statement.execute("""
                    INSERT INTO instrumentos VALUES
                    (1, 'Instrumento', 'Tipo', 'Descripción', '5-8', 10, 'DISPONIBLE',
                     'Instrucciones', 'Nunca|||Siempre', 'Pregunta 1|||Pregunta 2', 0)
                    """);
            statement.execute("""
                    CREATE TABLE aplicaciones (
                        id INTEGER PRIMARY KEY, codigo TEXT, estudiante TEXT, curso TEXT, instrumento_id INTEGER,
                        estado TEXT, progreso REAL, inicio TEXT, fin TEXT, respuestas TEXT, observacion TEXT,
                        student_id INTEGER
                    )
                    """);
            statement.execute("""
                    INSERT INTO aplicaciones VALUES
                    (1, 'PSI-OLD-1', 'Etiqueta histórica', '5 A', 1, 'PENDIENTE', 0,
                     '01-01-2024 10:00', NULL, '', '', NULL)
                    """);
            statement.execute("""
                    CREATE TABLE trazabilidad (
                        id INTEGER PRIMARY KEY, fecha_hora TEXT, usuario TEXT, accion TEXT
                    )
                    """);
            statement.execute("INSERT INTO trazabilidad VALUES (1, '01-01-2024 10:01', 'legacy', 'acción')");
        }
    }

    private void createMaterialsSchema() throws Exception {
        try (Connection connection = connect(materialsUrl);
             Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE instruments (
                        id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
                        name VARCHAR(160) NOT NULL,
                        type VARCHAR(160) NOT NULL,
                        description VARCHAR(2000) NOT NULL,
                        age_range VARCHAR(160) NOT NULL,
                        time_minutes INTEGER NOT NULL,
                        status VARCHAR(24) NOT NULL,
                        instructions VARCHAR(4000) NOT NULL,
                        scoreable BOOLEAN NOT NULL
                    )
                    """);
            statement.execute("""
                    CREATE TABLE instrument_scales (
                        instrument_id BIGINT NOT NULL,
                        position INTEGER NOT NULL,
                        option_text VARCHAR(160) NOT NULL
                    )
                    """);
            statement.execute("""
                    CREATE TABLE instrument_questions (
                        instrument_id BIGINT NOT NULL,
                        position INTEGER NOT NULL,
                        question_text VARCHAR(500) NOT NULL
                    )
                    """);
        }
    }

    private long count(String url, String table) throws Exception {
        try (Connection connection = connect(url);
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rows.next();
            return rows.getLong(1);
        }
    }

    private boolean tableExists(String url, String name) throws Exception {
        try (Connection connection = connect(url);
             ResultSet rows = connection.getMetaData().getTables(null, null, name, new String[]{"TABLE"})) {
            return rows.next();
        }
    }

    private Connection connect(String url) throws Exception {
        return DriverManager.getConnection(url, "sa", "");
    }
}
