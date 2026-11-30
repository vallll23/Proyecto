package cl.duoc.psicoevalua.migration;

import org.sqlite.SQLiteConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

public final class SqliteToH2Importer {
    public enum HistoricalMode {
        UNDECIDED,
        SKIP,
        ARCHIVE
    }

    public record Options(
            Path sourceCopy,
            String materialsUrl,
            String evaluationUrl,
            Path backupDirectory,
            HistoricalMode historicalMode,
            boolean apply) {}

    public record SourceCounts(long users, long instruments, long applications, long traces) {}
    public record TargetCounts(
            long instruments, long activeApplications, long archivedApplications, long archivedTraces) {}
    public record Result(
            SourceCounts source,
            TargetCounts before,
            TargetCounts after,
            int instrumentsInserted,
            int applicationsArchived,
            int tracesArchived,
            boolean applied) {}

    private static final String SEPARATOR = "|||";
    private static final String ASSIGNMENT_ARCHIVE_TABLE = "legacy_assignment_archive";
    private static final String TRACE_ARCHIVE_TABLE = "legacy_traceability_archive";

    public Result run(Options options) throws SQLException, IOException {
        validateOptions(options);
        SourceData source = readSource(options.sourceCopy());
        validateSource(source);

        try (Connection materials = openH2(options.materialsUrl(), "MATERIALS");
             Connection evaluations = openH2(options.evaluationUrl(), "EVALUATION")) {
            requireTable(materials, "instruments");
            requireTable(materials, "instrument_scales");
            requireTable(materials, "instrument_questions");

            SourceCounts sourceCounts = new SourceCounts(
                    source.users(),
                    source.instruments().size(),
                    source.applications().size(),
                    source.traces().size());
            TargetCounts before = targetCounts(materials, evaluations);

            int instrumentsToInsert = countNewInstruments(materials, source.instruments());
            int tracesToArchive = countNewTraces(evaluations, source.traces());
            int applicationsToArchive = options.historicalMode() == HistoricalMode.ARCHIVE
                    ? countNewApplications(evaluations, source.applications())
                    : 0;

            if (!options.apply()) {
                return new Result(sourceCounts, before, before,
                        instrumentsToInsert, applicationsToArchive, tracesToArchive, false);
            }

            backup(materials, options.backupDirectory(), "materials");
            backup(evaluations, options.backupDirectory(), "evaluation");
            importInstruments(materials, source.instruments());
            if (options.historicalMode() == HistoricalMode.ARCHIVE) {
                archiveApplications(evaluations, source.applications(), source.instruments());
            }
            archiveTraces(evaluations, source.traces());

            return new Result(sourceCounts, before, targetCounts(materials, evaluations),
                    instrumentsToInsert, applicationsToArchive, tracesToArchive, true);
        }
    }

    private void validateOptions(Options options) throws IOException {
        Objects.requireNonNull(options.sourceCopy(), "--source-copy is required");
        Objects.requireNonNull(options.historicalMode(), "--historical-mode is required");
        if (options.apply() && options.historicalMode() == HistoricalMode.UNDECIDED) {
            throw new IllegalArgumentException(
                    "Applying requires --historical-mode=skip or --historical-mode=archive.");
        }
        if (options.materialsUrl() == null || !options.materialsUrl().startsWith("jdbc:h2:file:")) {
            throw new IllegalArgumentException("--materials-url must point to a file-backed H2 database.");
        }
        if (options.evaluationUrl() == null || !options.evaluationUrl().startsWith("jdbc:h2:file:")) {
            throw new IllegalArgumentException("--evaluation-url must point to a file-backed H2 database.");
        }
        if (options.apply() && options.backupDirectory() == null) {
            throw new IllegalArgumentException("--backup-dir is required when applying.");
        }
        Path source = options.sourceCopy().toAbsolutePath().normalize();
        if (!Files.isRegularFile(source)) {
            throw new IllegalArgumentException("The SQLite copy does not exist: " + source);
        }
        String fileName = source.getFileName().toString().toLowerCase(Locale.ROOT);
        if (!fileName.contains("migration-copy") && !fileName.contains(".copy.")) {
            throw new IllegalArgumentException(
                    "Use a separate SQLite copy named with 'migration-copy' or '.copy.'; the source is read-only.");
        }
        if (options.apply()) {
            Path backup = options.backupDirectory().toAbsolutePath().normalize();
            if (backup.startsWith(source.getParent())) {
                throw new IllegalArgumentException("H2 backups must not be written beside the SQLite copy.");
            }
        }
    }

    private String existingDatabaseUrl(String url) {
        return url.toLowerCase(Locale.ROOT).contains("ifexists=true") ? url : url + ";IFEXISTS=TRUE";
    }

    private Connection openH2(String url, String service) throws SQLException {
        String username = System.getenv(service + "_DB_USERNAME");
        String password = System.getenv(service + "_DB_PASSWORD");
        return openH2(url, username, password);
    }

    Connection openH2(String url, String username, String password) throws SQLException {
        String databaseUrl = existingDatabaseUrl(url);
        Properties credentials = new Properties();
        credentials.setProperty("user", username == null ? "sa" : username);
        credentials.setProperty("password", password == null ? "" : password);
        return DriverManager.getConnection(databaseUrl, credentials);
    }

    private void validateSource(SourceData source) {
        Set<Long> instrumentIds = source.instruments().stream()
                .map(InstrumentRow::id)
                .collect(Collectors.toSet());
        for (InstrumentRow instrument : source.instruments()) {
            requirePositive(instrument.id(), "instrument ID");
            requireLength(instrument.name(), 160, "instrument name");
            requireLength(instrument.type(), 160, "instrument type");
            requireLength(instrument.description(), 2000, "instrument description");
            requireLength(instrument.ageRange(), 160, "instrument age range");
            requireLength(instrument.instructions(), 4000, "instrument instructions");
            requireValue(Set.of("DISPONIBLE", "NO_DISPONIBLE", "PENDIENTE").contains(instrument.status()),
                    "instrument status");
            instrument.scale().forEach(value -> requireLength(value, 160, "scale option"));
            instrument.questions().forEach(value -> requireLength(value, 500, "instrument question"));
        }
        for (ApplicationRow application : source.applications()) {
            requirePositive(application.id(), "application ID");
            requireLength(application.code(), 32, "application code");
            requireLength(application.studentName(), 120, "application student label");
            requireLength(application.course(), 80, "application course");
            requireLength(application.startedAt(), 40, "application start time");
            if (application.finishedAt() != null) {
                requireLength(application.finishedAt(), 40, "application finish time");
            }
            requireValue(Set.of("PENDIENTE", "EN_DESARROLLO", "FINALIZADA", "REVISADA")
                    .contains(application.status()), "application status");
            requireValue(Float.isFinite(application.progress())
                    && application.progress() >= 0f && application.progress() <= 1f, "application progress");
            requireValue(instrumentIds.contains(application.instrumentId()),
                    "application instrument reference");
        }
        for (TraceRow trace : source.traces()) {
            requirePositive(trace.id(), "traceability ID");
            requireLength(trace.dateTime(), 40, "traceability time");
            requireLength(trace.username(), 254, "traceability username");
        }
    }

    private void requirePositive(long value, String field) {
        requireValue(value > 0, field);
    }

    private void requireLength(String value, int maxLength, String field) {
        requireValue(value != null && value.length() <= maxLength, field);
    }

    private void requireValue(boolean valid, String field) {
        if (!valid) {
            throw new IllegalStateException("SQLite contains an invalid or unsupported " + field + "; no rows were changed.");
        }
    }

    private SourceData readSource(Path sourceCopy) throws SQLException {
        SQLiteConfig config = new SQLiteConfig();
        config.setReadOnly(true);
        try (Connection source = DriverManager.getConnection(
                "jdbc:sqlite:" + sourceCopy.toAbsolutePath().normalize(), config.toProperties())) {
            source.setReadOnly(true);
            for (String table : List.of("usuarios", "instrumentos", "aplicaciones", "trazabilidad")) {
                requireTable(source, table);
            }
            List<InstrumentRow> instruments = readInstruments(source);
            return new SourceData(
                    count(source, "usuarios"),
                    instruments,
                    readApplications(source),
                    readTraces(source));
        }
    }

    private List<InstrumentRow> readInstruments(Connection source) throws SQLException {
        List<InstrumentRow> result = new ArrayList<>();
        try (Statement statement = source.createStatement();
             ResultSet rows = statement.executeQuery("""
                     SELECT id, nombre, tipo, descripcion, rango_edad, tiempo_min, estado,
                            instrucciones, escala, preguntas, puntuable
                     FROM instrumentos ORDER BY id
                     """)) {
            while (rows.next()) {
                result.add(new InstrumentRow(
                        rows.getLong("id"),
                        rows.getString("nombre"),
                        rows.getString("tipo"),
                        rows.getString("descripcion"),
                        rows.getString("rango_edad"),
                        rows.getInt("tiempo_min"),
                        rows.getString("estado"),
                        rows.getString("instrucciones"),
                        split(rows.getString("escala")),
                        split(rows.getString("preguntas")),
                        rows.getInt("puntuable") != 0));
            }
        }
        return List.copyOf(result);
    }

    private List<ApplicationRow> readApplications(Connection source) throws SQLException {
        List<ApplicationRow> result = new ArrayList<>();
        try (Statement statement = source.createStatement();
             ResultSet rows = statement.executeQuery("""
                     SELECT id, codigo, estudiante, curso, instrumento_id, estado, progreso,
                            inicio, fin, respuestas, observacion, student_id
                     FROM aplicaciones ORDER BY id
                     """)) {
            while (rows.next()) {
                long studentIdValue = rows.getLong("student_id");
                Long sourceStudentId = rows.wasNull() ? null : studentIdValue;
                result.add(new ApplicationRow(
                        rows.getLong("id"),
                        rows.getString("codigo"),
                        rows.getString("estudiante"),
                        rows.getString("curso"),
                        rows.getLong("instrumento_id"),
                        rows.getString("estado"),
                        rows.getFloat("progreso"),
                        rows.getString("inicio"),
                        rows.getString("fin"),
                        rows.getString("respuestas"),
                        rows.getString("observacion"),
                        sourceStudentId));
            }
        }
        return List.copyOf(result);
    }

    private List<TraceRow> readTraces(Connection source) throws SQLException {
        List<TraceRow> result = new ArrayList<>();
        try (Statement statement = source.createStatement();
             ResultSet rows = statement.executeQuery("""
                     SELECT id, fecha_hora, usuario, accion FROM trazabilidad ORDER BY id
                     """)) {
            while (rows.next()) {
                result.add(new TraceRow(
                        rows.getLong("id"),
                        rows.getString("fecha_hora"),
                        rows.getString("usuario"),
                        rows.getString("accion")));
            }
        }
        return List.copyOf(result);
    }

    private List<String> split(String value) {
        if (value == null || value.isEmpty()) return List.of();
        return List.of(value.split(java.util.regex.Pattern.quote(SEPARATOR), -1));
    }

    private int countNewInstruments(Connection target, List<InstrumentRow> source) throws SQLException {
        int count = 0;
        for (InstrumentRow row : source) {
            if (!instrumentExists(target, row.id())) {
                if (instrumentNameExists(target, row.name())) {
                    throw new IllegalStateException("Instrument name conflict detected; no rows were changed.");
                }
                count++;
            } else if (!instrumentMatches(target, row)) {
                throw new IllegalStateException("Instrument ID conflict detected; no rows were changed.");
            }
        }
        return count;
    }

    private boolean instrumentNameExists(Connection target, String name) throws SQLException {
        try (PreparedStatement query = target.prepareStatement(
                "SELECT 1 FROM instruments WHERE LOWER(name) = LOWER(?)")) {
            query.setString(1, name);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next();
            }
        }
    }

    private boolean instrumentExists(Connection target, long id) throws SQLException {
        try (PreparedStatement query = target.prepareStatement("SELECT 1 FROM instruments WHERE id = ?")) {
            query.setLong(1, id);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next();
            }
        }
    }

    private boolean instrumentMatches(Connection target, InstrumentRow row) throws SQLException {
        try (PreparedStatement query = target.prepareStatement("""
                SELECT name, type, description, age_range, time_minutes, status, instructions, scoreable
                FROM instruments WHERE id = ?
                """)) {
            query.setLong(1, row.id());
            try (ResultSet existing = query.executeQuery()) {
                if (!existing.next()) return false;
                boolean fieldsMatch = Objects.equals(existing.getString("name"), row.name())
                        && Objects.equals(existing.getString("type"), row.type())
                        && Objects.equals(existing.getString("description"), row.description())
                        && Objects.equals(existing.getString("age_range"), row.ageRange())
                        && existing.getInt("time_minutes") == row.timeMinutes()
                        && Objects.equals(existing.getString("status"), row.status())
                        && Objects.equals(existing.getString("instructions"), row.instructions())
                        && existing.getBoolean("scoreable") == row.scoreable();
                return fieldsMatch
                        && readChildren(target, "instrument_scales", "option_text", row.id()).equals(row.scale())
                        && readChildren(target, "instrument_questions", "question_text", row.id()).equals(row.questions());
            }
        }
    }

    private List<String> readChildren(Connection connection, String table, String column, long instrumentId)
            throws SQLException {
        List<String> values = new ArrayList<>();
        String sql = "SELECT " + column + " FROM " + table + " WHERE instrument_id = ? ORDER BY position";
        try (PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, instrumentId);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) values.add(rows.getString(1));
            }
        }
        return values;
    }

    private int countNewApplications(Connection target, List<ApplicationRow> source) throws SQLException {
        if (!tableExists(target, ASSIGNMENT_ARCHIVE_TABLE)) return source.size();
        int count = 0;
        for (ApplicationRow row : source) {
            if (!applicationExists(target, row.id())) {
                if (applicationCodeExists(target, row.code())) {
                    throw new IllegalStateException("Historical application code conflict detected.");
                }
                count++;
            } else if (!applicationMatches(target, row)) {
                throw new IllegalStateException("Historical application conflict detected; no rows were changed.");
            }
        }
        return count;
    }

    private boolean applicationCodeExists(Connection target, String code) throws SQLException {
        try (PreparedStatement query = target.prepareStatement(
                "SELECT 1 FROM legacy_assignment_archive WHERE code = ?")) {
            query.setString(1, code);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next();
            }
        }
    }

    private int countNewTraces(Connection target, List<TraceRow> source) throws SQLException {
        if (tableExists(target, TRACE_ARCHIVE_TABLE)) {
            int count = 0;
            for (TraceRow row : source) {
                if (!traceExists(target, row.id())) {
                    count++;
                } else if (!traceMatches(target, row)) {
                    throw new IllegalStateException("Traceability conflict detected; no rows were changed.");
                }
            }
            return count;
        }
        return source.size();
    }

    private boolean applicationExists(Connection target, long id) throws SQLException {
        try (PreparedStatement query = target.prepareStatement(
                "SELECT 1 FROM " + ASSIGNMENT_ARCHIVE_TABLE + " WHERE source_id = ?")) {
            query.setLong(1, id);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next();
            }
        }
    }

    private boolean applicationMatches(Connection target, ApplicationRow row) throws SQLException {
        try (PreparedStatement query = target.prepareStatement("""
                SELECT code, student_id, source_student_id, student_name, course, instrument_id,
                       status, progress, started_at_text, finished_at_text, responses_text, observation
                FROM legacy_assignment_archive WHERE source_id = ?
                """)) {
            query.setLong(1, row.id());
            try (ResultSet existing = query.executeQuery()) {
                return existing.next()
                        && existing.getString("code").equals(row.code())
                        && existing.getObject("student_id") == null
                        && Objects.equals(nullableLong(existing, "source_student_id"), row.sourceStudentId())
                        && existing.getString("student_name").equals(row.studentName())
                        && existing.getString("course").equals(row.course())
                        && existing.getLong("instrument_id") == row.instrumentId()
                        && existing.getString("status").equals(row.status())
                        && Float.compare(existing.getFloat("progress"), row.progress()) == 0
                        && existing.getString("started_at_text").equals(row.startedAt())
                        && Objects.equals(existing.getString("finished_at_text"), row.finishedAt())
                        && existing.getString("responses_text").equals(row.responses())
                        && existing.getString("observation").equals(row.observation());
            }
        }
    }

    private Long nullableLong(ResultSet rows, String column) throws SQLException {
        long value = rows.getLong(column);
        return rows.wasNull() ? null : value;
    }

    private boolean traceExists(Connection target, long id) throws SQLException {
        try (PreparedStatement query = target.prepareStatement(
                "SELECT 1 FROM " + TRACE_ARCHIVE_TABLE + " WHERE source_id = ?")) {
            query.setLong(1, id);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next();
            }
        }
    }

    private boolean traceMatches(Connection target, TraceRow row) throws SQLException {
        try (PreparedStatement query = target.prepareStatement("""
                SELECT event_time_text, username, action FROM legacy_traceability_archive WHERE source_id = ?
                """)) {
            query.setLong(1, row.id());
            try (ResultSet existing = query.executeQuery()) {
                return existing.next()
                        && existing.getString("event_time_text").equals(row.dateTime())
                        && existing.getString("username").equals(row.username())
                        && existing.getString("action").equals(row.action());
            }
        }
    }

    private TargetCounts targetCounts(Connection materials, Connection evaluations) throws SQLException {
        return new TargetCounts(
                count(materials, "instruments"),
                tableExists(evaluations, "assignments") ? count(evaluations, "assignments") : 0,
                tableExists(evaluations, ASSIGNMENT_ARCHIVE_TABLE)
                        ? count(evaluations, ASSIGNMENT_ARCHIVE_TABLE) : 0,
                tableExists(evaluations, TRACE_ARCHIVE_TABLE)
                        ? count(evaluations, TRACE_ARCHIVE_TABLE) : 0);
    }

    private void importInstruments(Connection target, List<InstrumentRow> rows) throws SQLException {
        target.setAutoCommit(false);
        try {
            for (InstrumentRow row : rows) {
                if (instrumentExists(target, row.id())) continue;
                try (PreparedStatement insert = target.prepareStatement("""
                        INSERT INTO instruments
                        (id, name, type, description, age_range, time_minutes, status, instructions, scoreable)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """)) {
                    insert.setLong(1, row.id());
                    insert.setString(2, row.name());
                    insert.setString(3, row.type());
                    insert.setString(4, row.description());
                    insert.setString(5, row.ageRange());
                    insert.setInt(6, row.timeMinutes());
                    insert.setString(7, row.status());
                    insert.setString(8, row.instructions());
                    insert.setBoolean(9, row.scoreable());
                    insert.executeUpdate();
                }
                insertChildren(target, "instrument_scales", "option_text", row.id(), row.scale());
                insertChildren(target, "instrument_questions", "question_text", row.id(), row.questions());
            }
            target.commit();
        } catch (SQLException | RuntimeException exception) {
            target.rollback();
            throw exception;
        } finally {
            target.setAutoCommit(true);
        }
        long nextId = maxId(target, "instruments") + 1;
        try (Statement statement = target.createStatement()) {
            statement.execute("ALTER TABLE instruments ALTER COLUMN id RESTART WITH " + nextId);
        }
    }

    private void insertChildren(Connection target, String table, String column, long instrumentId, List<String> values)
            throws SQLException {
        String sql = "INSERT INTO " + table + " (instrument_id, position, " + column + ") VALUES (?, ?, ?)";
        try (PreparedStatement insert = target.prepareStatement(sql)) {
            for (int position = 0; position < values.size(); position++) {
                insert.setLong(1, instrumentId);
                insert.setInt(2, position);
                insert.setString(3, values.get(position));
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    private void archiveApplications(
            Connection target, List<ApplicationRow> applications, List<InstrumentRow> instruments)
            throws SQLException {
        requireArchiveTables(target);
        var knownInstruments = instruments.stream().map(InstrumentRow::id).collect(java.util.stream.Collectors.toSet());
        for (ApplicationRow application : applications) {
            if (!knownInstruments.contains(application.instrumentId())) {
                throw new IllegalStateException(
                        "Historical application references a missing instrument; no archive rows were changed.");
            }
        }
        target.setAutoCommit(false);
        try {
            for (ApplicationRow row : applications) {
                if (applicationExists(target, row.id())) continue;
                try (PreparedStatement insert = target.prepareStatement("""
                        INSERT INTO legacy_assignment_archive
                        (source_id, code, student_id, source_student_id, student_name, course, instrument_id,
                         psychologist_id, status, progress, started_at_text, finished_at_text,
                         responses_text, observation)
                        VALUES (?, ?, NULL, ?, ?, ?, ?, NULL, ?, ?, ?, ?, ?, ?)
                        """)) {
                    insert.setLong(1, row.id());
                    insert.setString(2, row.code());
                    if (row.sourceStudentId() == null) insert.setNull(3, java.sql.Types.BIGINT);
                    else insert.setLong(3, row.sourceStudentId());
                    insert.setString(4, row.studentName());
                    insert.setString(5, row.course());
                    insert.setLong(6, row.instrumentId());
                    insert.setString(7, row.status());
                    insert.setFloat(8, row.progress());
                    insert.setString(9, row.startedAt());
                    insert.setString(10, row.finishedAt());
                    insert.setString(11, row.responses());
                    insert.setString(12, row.observation());
                    insert.executeUpdate();
                }
            }
            target.commit();
        } catch (SQLException | RuntimeException exception) {
            target.rollback();
            throw exception;
        } finally {
            target.setAutoCommit(true);
        }
    }

    private void archiveTraces(Connection target, List<TraceRow> traces) throws SQLException {
        requireArchiveTables(target);
        target.setAutoCommit(false);
        try {
            for (TraceRow row : traces) {
                if (traceExists(target, row.id())) continue;
                try (PreparedStatement insert = target.prepareStatement("""
                        INSERT INTO legacy_traceability_archive (source_id, event_time_text, username, action)
                        VALUES (?, ?, ?, ?)
                        """)) {
                    insert.setLong(1, row.id());
                    insert.setString(2, row.dateTime());
                    insert.setString(3, row.username());
                    insert.setString(4, row.action());
                    insert.executeUpdate();
                }
            }
            target.commit();
        } catch (SQLException | RuntimeException exception) {
            target.rollback();
            throw exception;
        } finally {
            target.setAutoCommit(true);
        }
    }

    private void requireArchiveTables(Connection target) throws SQLException {
        try (Statement statement = target.createStatement()) {
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS legacy_assignment_archive (
                        source_id BIGINT PRIMARY KEY,
                        code VARCHAR(32) NOT NULL UNIQUE,
                        student_id BIGINT NULL,
                        source_student_id BIGINT NULL,
                        student_name VARCHAR(120) NOT NULL,
                        course VARCHAR(80) NOT NULL,
                        instrument_id BIGINT NOT NULL,
                        psychologist_id BIGINT NULL,
                        status VARCHAR(24) NOT NULL,
                        progress REAL NOT NULL,
                        started_at_text VARCHAR(40) NOT NULL,
                        finished_at_text VARCHAR(40),
                        responses_text CLOB NOT NULL,
                        observation CLOB NOT NULL
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS legacy_traceability_archive (
                        source_id BIGINT PRIMARY KEY,
                        event_time_text VARCHAR(40) NOT NULL,
                        username VARCHAR(254) NOT NULL,
                        action CLOB NOT NULL
                    )
                    """);
        }
    }

    private void backup(Connection target, Path backupDirectory, String name) throws SQLException, IOException {
        if (!target.getMetaData().getURL().startsWith("jdbc:h2:file:")) return;
        Files.createDirectories(backupDirectory);
        Path destination = backupDirectory.resolve(
                name + "-before-sqlite-import-" + java.time.Instant.now().toEpochMilli() + ".zip");
        String escaped = destination.toAbsolutePath().toString().replace('\\', '/').replace("'", "''");
        try (Statement statement = target.createStatement()) {
            statement.execute("BACKUP TO '" + escaped + "'");
        }
    }

    private long maxId(Connection connection, String table) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT COALESCE(MAX(id), 0) FROM " + table)) {
            rows.next();
            return rows.getLong(1);
        }
    }

    private long count(Connection connection, String table) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rows.next();
            return rows.getLong(1);
        }
    }

    private void requireTable(Connection connection, String table) throws SQLException {
        if (!tableExists(connection, table)) {
            throw new IllegalStateException("Required table is missing: " + table);
        }
    }

    private boolean tableExists(Connection connection, String table) throws SQLException {
        try (ResultSet tables = connection.getMetaData().getTables(null, null, table.toUpperCase(Locale.ROOT),
                new String[]{"TABLE"})) {
            return tables.next();
        }
    }

    private record SourceData(
            long users,
            List<InstrumentRow> instruments,
            List<ApplicationRow> applications,
            List<TraceRow> traces) {}

    private record InstrumentRow(
            long id,
            String name,
            String type,
            String description,
            String ageRange,
            int timeMinutes,
            String status,
            String instructions,
            List<String> scale,
            List<String> questions,
            boolean scoreable) {}

    private record ApplicationRow(
            long id,
            String code,
            String studentName,
            String course,
            long instrumentId,
            String status,
            float progress,
            String startedAt,
            String finishedAt,
            String responses,
            String observation,
            Long sourceStudentId) {}

    private record TraceRow(long id, String dateTime, String username, String action) {}
}
