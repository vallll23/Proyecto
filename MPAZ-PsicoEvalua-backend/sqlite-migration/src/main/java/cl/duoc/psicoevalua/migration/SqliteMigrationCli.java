package cl.duoc.psicoevalua.migration;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class SqliteMigrationCli {
    private SqliteMigrationCli() {}

    public static void main(String[] args) throws Exception {
        Map<String, String> options = parse(args);
        if (options.containsKey("help")) {
            printUsage();
            return;
        }

        var historyMode = switch (options.getOrDefault("historical-mode", "undecided").toLowerCase()) {
            case "skip" -> SqliteToH2Importer.HistoricalMode.SKIP;
            case "archive" -> SqliteToH2Importer.HistoricalMode.ARCHIVE;
            case "undecided" -> SqliteToH2Importer.HistoricalMode.UNDECIDED;
            default -> throw new IllegalArgumentException("--historical-mode must be skip or archive.");
        };
        boolean apply = options.containsKey("apply");
        var source = Path.of(required(options, "source-copy"));
        var materialsUrl = required(options, "materials-url");
        var evaluationUrl = required(options, "evaluation-url");
        var backupDirectory = Path.of(options.getOrDefault("backup-dir", "data/migration-backups"));

        var result = new SqliteToH2Importer().run(new SqliteToH2Importer.Options(
                source, materialsUrl, evaluationUrl, backupDirectory, historyMode, apply));
        printResult(result, historyMode);
    }

    private static Map<String, String> parse(String[] args) {
        Map<String, String> values = new HashMap<>();
        for (int index = 0; index < args.length; index++) {
            String argument = args[index];
            if (!argument.startsWith("--")) {
                throw new IllegalArgumentException("Unexpected argument.");
            }
            String option = argument.substring(2);
            int equals = option.indexOf('=');
            if (equals >= 0) {
                values.put(option.substring(0, equals), option.substring(equals + 1));
            } else if (option.equals("apply") || option.equals("help")) {
                values.put(option, "true");
            } else {
                if (index + 1 >= args.length || args[index + 1].startsWith("--")) {
                    throw new IllegalArgumentException("Missing value for --" + option + ".");
                }
                values.put(option, args[++index]);
            }
        }
        return values;
    }

    private static String required(Map<String, String> options, String name) {
        String value = options.get(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("--" + name + " is required.");
        }
        return value;
    }

    private static void printResult(
            SqliteToH2Importer.Result result, SqliteToH2Importer.HistoricalMode historicalMode) {
        System.out.printf(
                "SQLite counts: users_omitted=%d, instruments=%d, applications=%d, traces=%d%n",
                result.source().users(), result.source().instruments(),
                result.source().applications(), result.source().traces());
        System.out.printf(
                "H2 before: instruments=%d, active_applications=%d, archived_applications=%d, archived_traces=%d%n",
                result.before().instruments(), result.before().activeApplications(),
                result.before().archivedApplications(),
                result.before().archivedTraces());
        System.out.printf("historical_mode=%s%n", historicalMode);
        System.out.printf(
                "inserted_or_archived: instruments=%d, applications=%d, traces=%d%n",
                result.instrumentsInserted(), result.applicationsArchived(), result.tracesArchived());
        if (result.applied()) {
            System.out.printf(
                    "H2 after: instruments=%d, active_applications=%d, archived_applications=%d, archived_traces=%d%n",
                    result.after().instruments(), result.after().activeApplications(),
                    result.after().archivedApplications(),
                    result.after().archivedTraces());
        } else {
            System.out.println("DRY RUN ONLY: no H2 rows were changed.");
            if (historicalMode == SqliteToH2Importer.HistoricalMode.UNDECIDED) {
                System.out.println("Choose --historical-mode=skip or --historical-mode=archive before applying.");
            }
        }
    }

    private static void printUsage() {
        System.out.println("""
                SQLite to H2 migration (dry-run by default)
                Required:
                  --source-copy <file named *migration-copy* or *.copy.*>
                  --materials-url <jdbc:h2:file:...>
                  --evaluation-url <jdbc:h2:file:...>
                Optional:
                  --historical-mode skip|archive   Required for --apply
                  --backup-dir <directory>         Default: data/migration-backups
                  --apply                          Write to H2; otherwise report only
                The identity database and SQLite user accounts are never imported.
                Stop materials-service and evaluation-service before migration access.
                """);
    }
}
