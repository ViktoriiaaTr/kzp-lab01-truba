package ua.lpnu.kzp;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Читає CSV обмінного пункту та відновлює поліморфні валютні операції. */
public final class ExchangeCsvImporter {

    private ExchangeCsvImporter() {
    }

    /**
     * Читає файл цілком у UTF-8, розбирає документ і відновлює операції.
     * Порожній файл і файл лише із заголовком повертають порожній список.
     *
     * @param path шлях до CSV-файла
     * @return незмінний список купівель і продажів у початковому порядку
     * @throws DataStorageException якщо файл неможливо прочитати або дані некоректні
     */
    public static List<ExchangeOperation> read(Path path) throws DataStorageException {
        Objects.requireNonNull(path, "Шлях CSV не може бути null");

        final String content;
        try {
            content = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException | SecurityException exception) {
            throw new DataStorageException("Не вдалося прочитати CSV-файл: " + path, exception);
        }

        List<List<String>> rows = CsvParser.parseDocument(content);
        if (rows.isEmpty()) {
            return List.of();
        }

        List<String> header = rows.get(0);
        List<ExchangeOperation> restored = new ArrayList<>();
        for (int rowIndex = 1; rowIndex < rows.size(); rowIndex++) {
            try {
                restored.add(ExchangeOperation.fromCsvFields(header, rows.get(rowIndex)));
            } catch (DataStorageException exception) {
                throw new DataStorageException(
                        "Помилка відновлення CSV-запису " + rowIndex + ": "
                                + exception.getMessage(),
                        exception);
            }
        }
        return List.copyOf(restored);
    }
}