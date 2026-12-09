package ua.lpnu.kzp;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Точка входу програми.
 * Читає вхідні операції, зберігає їх у Repository, формує звіт і виконує CSV round-trip.
 */
public final class Main {

    private static final String VERSION = "1.0.0";
    private static final Path DEFAULT_INPUT = Path.of("data", "input.csv");
    private static final Path DEFAULT_OUTPUT = Path.of("out", "report.txt");
    private static final Path DEFAULT_CSV_EXPORT = Path.of(
            "target", "data", "exchange-operations.csv");
    private static final double FILTER_THRESHOLD = 100.0;

    private Main() {
    }

    /**
     * Запускає програму з аргументами командного рядка.
     *
     * @param args аргументи --help, --version, --input та --output
     */
    public static void main(String[] args) {
        Path input = DEFAULT_INPUT;
        Path output = DEFAULT_OUTPUT;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            switch (arg) {
                case "--help" -> {
                    printHelp();
                    return;
                }
                case "--version" -> {
                    System.out.printf("Application version: %s%n", VERSION);
                    return;
                }
                case "--input" -> {
                    if (i + 1 < args.length) {
                        input = Path.of(args[++i]);
                    } else {
                        System.err.println("Помилка: --input потребує шлях до файлу");
                        return;
                    }
                }
                case "--output" -> {
                    if (i + 1 < args.length) {
                        output = Path.of(args[++i]);
                    } else {
                        System.err.println("Помилка: --output потребує шлях до файлу");
                        return;
                    }
                }
                default -> {
                    System.err.println("Невідомий аргумент: " + arg);
                    printHelp();
                    return;
                }
            }
        }

        List<String> lines;
        try {
            lines = FileIO.readLines(input);
        } catch (IOException exception) {
            System.err.println("Не вдалося прочитати файл: " + input);
            System.err.println(exception.getMessage());
            return;
        }

        Repository<ExchangeOperation> repository = new Repository<>();
        List<String> errors = new ArrayList<>();

        for (int i = 0; i < lines.size(); i++) {
            try {
                repository.add(ExchangeOperation.fromCsv(lines.get(i)));
            } catch (IllegalArgumentException exception) {
                errors.add("Рядок " + (i + 1) + ": " + exception.getMessage());
            }
        }

        List<ExchangeOperation> records = repository.all();
        ExchangeSummary summary = Calculator.calculate(records);
        ExchangeQueries queries = new ExchangeQueries(records);
        String report = Reporter.formatReport(summary, errors, queries, FILTER_THRESHOLD);
        report += System.lineSeparator() + createCsvRoundTripReport(records);

        System.out.print(report);

        try {
            FileIO.writeReport(output, report);
        } catch (IOException exception) {
            System.err.println("Не вдалося записати звіт: " + output);
            System.err.println(exception.getMessage());
        }
    }

    /**
     * Експортує записи та відновлює їх з CSV для перевірки наскрізного циклу.
     *
     * @param records початковий незмінний знімок сховища
     * @return текст зі шляхом, кількістю записів і результатом порівняння
     */
    private static String createCsvRoundTripReport(List<ExchangeOperation> records) {
        try {
            CsvExporter.write(DEFAULT_CSV_EXPORT, ExchangeOperation.class, records);
            List<ExchangeOperation> restored = ExchangeCsvImporter.read(DEFAULT_CSV_EXPORT);
            boolean equal = records.equals(restored);
            if (!equal) {
                throw new DataStorageException(
                        "Початкові та відновлені CSV-об'єкти не збігаються");
            }
            return "----- CSV export / import -----" + System.lineSeparator()
                    + "CSV-файл: " + DEFAULT_CSV_EXPORT + System.lineSeparator()
                    + "Експортовано операцій: " + records.size() + System.lineSeparator()
                    + "Відновлено операцій: " + restored.size() + System.lineSeparator()
                    + "Round-trip (equals): PASS" + System.lineSeparator();
        } catch (DataStorageException exception) {
            System.err.println("Помилка CSV export/import: " + exception.getMessage());
            throw new IllegalStateException("CSV round-trip не виконано", exception);
        }
    }

    /** Виводить довідку про використання програми. */
    private static void printHelp() {
        System.out.println("Використання: java -jar lab01-1.0.0.jar [--help] [--version] [--input <файл>] [--output <файл>]");
        System.out.println("  --help            показати цю довідку");
        System.out.println("  --version         показати версію програми");
        System.out.println("  --input <файл>    шлях до вхідного CSV-файлу (за замовчуванням data/input.csv)");
        System.out.println("  --output <файл>   шлях до вихідного файлу звіту (за замовчуванням out/report.txt)");
    }
}