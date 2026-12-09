package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ExchangeCsvImporterTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void readsEmptyFileAndHeaderOnlyFile() throws Exception {
        Path empty = temporaryDirectory.resolve("empty.csv");
        Files.writeString(empty, "", StandardCharsets.UTF_8);
        assertEquals(List.of(), ExchangeCsvImporter.read(empty));

        Path headerOnly = temporaryDirectory.resolve("header.csv");
        Files.writeString(headerOnly, "сума,валюта,дата,вид,курс\n", StandardCharsets.UTF_8);
        assertEquals(List.of(), ExchangeCsvImporter.read(headerOnly));
    }

    @Test
    void rejectsWrongFieldCountAndUnknownEnum() throws Exception {
        Path wrongCount = temporaryDirectory.resolve("wrong-count.csv");
        Files.writeString(wrongCount,
                "сума,валюта,дата,вид,курс\n100,USD,2026-11-01,PURCHASE\n",
                StandardCharsets.UTF_8);
        assertThrows(DataStorageException.class, () -> ExchangeCsvImporter.read(wrongCount));

        Path unknownEnum = temporaryDirectory.resolve("unknown-enum.csv");
        Files.writeString(unknownEnum,
                "сума,валюта,дата,вид,курс\n100,USD,2026-11-01,UNKNOWN,41.5\n",
                StandardCharsets.UTF_8);
        DataStorageException exception = assertThrows(
                DataStorageException.class, () -> ExchangeCsvImporter.read(unknownEnum));
        assertTrue(exception.getCause() instanceof DataStorageException);
        assertInstanceOf(IllegalArgumentException.class, exception.getCause().getCause());
    }

    @Test
    void wrapsNumberDateAndFileErrorsWithCauses() throws Exception {
        Path badNumber = temporaryDirectory.resolve("bad-number.csv");
        Files.writeString(badNumber,
                "сума,валюта,дата,вид,курс\nabc,USD,2026-11-01,PURCHASE,41.5\n",
                StandardCharsets.UTF_8);
        DataStorageException numberException = assertThrows(
                DataStorageException.class, () -> ExchangeCsvImporter.read(badNumber));
        assertInstanceOf(NumberFormatException.class,
                numberException.getCause().getCause());

        Path badDate = temporaryDirectory.resolve("bad-date.csv");
        Files.writeString(badDate,
                "сума,валюта,дата,вид,курс\n100,USD,not-a-date,PURCHASE,41.5\n",
                StandardCharsets.UTF_8);
        DataStorageException dateException = assertThrows(
                DataStorageException.class, () -> ExchangeCsvImporter.read(badDate));
        assertInstanceOf(java.time.format.DateTimeParseException.class,
                dateException.getCause().getCause());

        DataStorageException fileException = assertThrows(
                DataStorageException.class, () -> ExchangeCsvImporter.read(temporaryDirectory));
        assertInstanceOf(IOException.class, fileException.getCause());
    }
}