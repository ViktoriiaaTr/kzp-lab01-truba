package ua.lpnu.kzp;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** Універсально експортує поля, позначені {@link CsvColumn}, у CSV через Reflection. */
public final class CsvExporter {

    private CsvExporter() {
    }

    /**
     * Записує анотовані поля об'єктів у CSV.
     *
     * @param <T> тип записів
     * @param path шлях до вихідного CSV-файла
     * @param type клас записів; потрібний і для порожнього списку
     * @param records об'єкти для експорту
     * @throws DataStorageException якщо клас не має CSV-полів, рефлексія або запис файла завершилися помилкою
     */
    public static <T> void write(Path path, Class<T> type, List<? extends T> records)
            throws DataStorageException {
        Objects.requireNonNull(path, "Шлях CSV не може бути null");
        Objects.requireNonNull(type, "Клас записів не може бути null");
        Objects.requireNonNull(records, "Список записів не може бути null");

        List<Field> fields = annotatedFields(type);
        validateColumnNames(fields, type);

        StringBuilder csv = new StringBuilder();
        csv.append(fields.stream()
                .map(field -> escape(field.getAnnotation(CsvColumn.class).value()))
                .collect(Collectors.joining(",")));
        csv.append(System.lineSeparator());

        for (T record : records) {
            if (record == null) {
                throw new DataStorageException("Список для експорту містить null");
            }
            if (!type.isInstance(record)) {
                throw new DataStorageException("Об'єкт не належить до типу " + type.getName());
            }

            List<String> values = new ArrayList<>(fields.size());
            for (Field field : fields) {
                try {
                    if (!field.trySetAccessible()) {
                        IllegalAccessException cause = new IllegalAccessException(
                                "Неможливо відкрити поле " + field.getName());
                        throw new DataStorageException(
                                "Немає доступу до поля " + field.getName(), cause);
                    }
                    Object value = field.get(record);
                    values.add(escape(value == null ? "" : String.valueOf(value)));
                } catch (IllegalAccessException | SecurityException exception) {
                    throw new DataStorageException(
                            "Не вдалося прочитати поле " + field.getName(), exception);
                }
            }
            csv.append(String.join(",", values)).append(System.lineSeparator());
        }

        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(path, csv.toString(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE);
        } catch (IOException | SecurityException exception) {
            throw new DataStorageException("Не вдалося записати CSV-файл: " + path, exception);
        }
    }

    /**
     * Повертає всі анотовані поля класу та його предків, відсортовані за Java-іменем.
     *
     * @param type клас, який досліджується
     * @return незмінний список полів
     * @throws DataStorageException якщо немає жодного анотованого поля
     */
    static List<Field> annotatedFields(Class<?> type) throws DataStorageException {
        List<Field> fields = new ArrayList<>();
        for (Class<?> current = type;
                current != null && current != Object.class;
                current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (field.isAnnotationPresent(CsvColumn.class)) {
                    if (Modifier.isStatic(field.getModifiers())) {
                        throw new DataStorageException(
                                "CSV-поле не може бути static: " + field.getName());
                    }
                    fields.add(field);
                }
            }
        }

        fields.sort(Comparator.comparing(Field::getName)
                .thenComparing(field -> field.getDeclaringClass().getName()));
        if (fields.isEmpty()) {
            throw new DataStorageException(
                    "Клас " + type.getName() + " не містить полів з @CsvColumn");
        }
        return List.copyOf(fields);
    }

    private static void validateColumnNames(List<Field> fields, Class<?> type)
            throws DataStorageException {
        Set<String> names = new HashSet<>();
        for (Field field : fields) {
            String name = field.getAnnotation(CsvColumn.class).value();
            if (name == null || name.isBlank()) {
                throw new DataStorageException(
                        "Порожня назва CSV-стовпця для поля " + field.getName());
            }
            if (!names.add(name)) {
                throw new DataStorageException(
                        "Повторювана назва CSV-стовпця '" + name + "' у класі " + type.getName());
            }
        }
    }

    /**
     * Екранує одне значення CSV за правилами подвійних лапок.
     *
     * @param value початкове текстове значення
     * @return CSV-сумісне значення
     */
    static String escape(String value) {
        boolean needsQuotes = value.indexOf(',') >= 0
                || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0
                || value.indexOf('\r') >= 0;
        if (!needsQuotes) {
            return value;
        }
        return '"' + value.replace("\"", "\"\"") + '"';
    }
}