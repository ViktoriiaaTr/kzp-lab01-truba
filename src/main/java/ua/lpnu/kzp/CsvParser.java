package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.List;

/** Розбирає цілий CSV-документ з урахуванням лапок і багаторядкових полів. */
public final class CsvParser {

    private CsvParser() {
    }

    /**
     * Розбирає CSV-документ на записи та поля.
     * <p>Коми й перенесення рядків усередині лапок залишаються частиною поля.
     * Подвійна лапка всередині quoted-поля задається двома лапками.</p>
     *
     * @param document повний текст CSV у будь-якому кодуванні, вже декодований у String
     * @return незмінний список записів; кожен запис також є незмінним списком полів
     * @throws DataStorageException якщо документ має некоректну структуру CSV
     */
    public static List<List<String>> parseDocument(String document)
            throws DataStorageException {
        if (document == null) {
            throw new DataStorageException("CSV-документ не може бути null");
        }
        if (document.isEmpty()) {
            return List.of();
        }

        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        boolean afterQuote = false;
        boolean atFieldStart = true;

        for (int i = 0; i < document.length(); i++) {
            char current = document.charAt(i);

            if (inQuotes) {
                if (current == '"') {
                    if (i + 1 < document.length() && document.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                        afterQuote = true;
                    }
                } else {
                    field.append(current);
                }
                continue;
            }

            if (afterQuote) {
                if (current == ',') {
                    addField(row, field);
                    atFieldStart = true;
                    afterQuote = false;
                } else if (current == '\n' || current == '\r') {
                    addField(row, field);
                    rows.add(List.copyOf(row));
                    row.clear();
                    atFieldStart = true;
                    afterQuote = false;
                    if (current == '\r' && i + 1 < document.length()
                            && document.charAt(i + 1) == '\n') {
                        i++;
                    }
                } else {
                    throw malformed(i, "Після закривальної лапки дозволено лише кому або кінець запису");
                }
                continue;
            }

            if (current == '"') {
                if (!atFieldStart) {
                    throw malformed(i, "Лапка всередині неекранованого поля");
                }
                inQuotes = true;
                atFieldStart = false;
            } else if (current == ',') {
                addField(row, field);
                atFieldStart = true;
            } else if (current == '\n' || current == '\r') {
                addField(row, field);
                rows.add(List.copyOf(row));
                row.clear();
                atFieldStart = true;
                if (current == '\r' && i + 1 < document.length()
                        && document.charAt(i + 1) == '\n') {
                    i++;
                }
            } else {
                field.append(current);
                atFieldStart = false;
            }
        }

        if (inQuotes) {
            throw new DataStorageException("Некоректний CSV: незакриті подвійні лапки");
        }

        // Кінцевий роздільник рядків не створює додатковий порожній запис.
        if (afterQuote || !atFieldStart || !row.isEmpty()) {
            addField(row, field);
            rows.add(List.copyOf(row));
        }

        return List.copyOf(rows);
    }

    private static void addField(List<String> row, StringBuilder field) {
        row.add(field.toString());
        field.setLength(0);
    }

    private static DataStorageException malformed(int position, String message) {
        return new DataStorageException(
                "Некоректний CSV у позиції " + position + ": " + message);
    }
}