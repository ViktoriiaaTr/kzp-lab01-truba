package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CsvExporterTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void writesExpectedDeterministicHeaderAndRecords() throws Exception {
        Path output = temporaryDirectory.resolve("exchange.csv");
        List<ExchangeOperation> records = List.of(
                new PurchaseOperation("USD", 100.0, 41.5, LocalDate.parse("2026-11-01")),
                new SaleOperation("EUR", 50.0, 45.0, LocalDate.parse("2026-11-02")));

        CsvExporter.write(output, ExchangeOperation.class, records);
        List<String> lines = Files.readAllLines(output);

        assertEquals("сума,валюта,дата,вид,курс", lines.get(0));
        assertEquals("100.0,USD,2026-11-01,PURCHASE,41.5", lines.get(1));
        assertEquals(3, lines.size());
    }

    @Test
    void writesHeaderForEmptyList() throws Exception {
        Path output = temporaryDirectory.resolve("empty.csv");

        CsvExporter.write(output, ExchangeOperation.class, List.of());

        assertEquals("сума,валюта,дата,вид,курс" + System.lineSeparator(),
                Files.readString(output));
    }

    @Test
    void escapesCommaQuotesAndLineBreaks() throws Exception {
        Path output = temporaryDirectory.resolve("quoted.csv");
        CsvExporter.write(output, QuotedRecord.class,
                List.of(new QuotedRecord("слово, 'тест'\nрядок із \"лапками\"")));

        String csv = Files.readString(output);
        assertTrue(csv.contains("\"слово, 'тест'\nрядок із \"\"лапками\"\"\""));
        assertEquals(List.of(List.of("текст"),
                        List.of("слово, 'тест'\nрядок із \"лапками\"")),
                CsvParser.parseDocument(csv));
    }

    @Test
    void rejectsClassWithoutAnnotatedFields() {
        assertThrows(DataStorageException.class,
                () -> CsvExporter.write(temporaryDirectory.resolve("none.csv"),
                        String.class, List.of("text")));
    }

    @Test
    void wrapsFileWriteFailureAndKeepsCause() {
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> CsvExporter.write(temporaryDirectory, ExchangeOperation.class, List.of()));

        assertTrue(exception.getCause() instanceof java.io.IOException
                || exception.getCause() instanceof SecurityException);
    }

    private static final class QuotedRecord {
        @CsvColumn("текст")
        private final String text;

        private QuotedRecord(String text) {
            this.text = text;
        }
    }
}