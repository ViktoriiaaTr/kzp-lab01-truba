package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CsvRoundTripTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void exportsAndRestoresAtLeastFivePolymorphicOperations() throws Exception {
        List<ExchangeOperation> original = List.of(
                new PurchaseOperation("USD", 100.0, 41.5, LocalDate.parse("2026-11-01")),
                new SaleOperation("EUR", 50.0, 45.0, LocalDate.parse("2026-11-02")),
                new PurchaseOperation("UAH", 200.0, 1.0, LocalDate.parse("2026-11-03")),
                new PurchaseOperation("USD", 150.0, 41.2, LocalDate.parse("2026-11-04")),
                new SaleOperation("EUR", 75.0, 44.9, LocalDate.parse("2026-11-05")),
                new SaleOperation("GBP", 25.0, 52.0, LocalDate.parse("2026-11-06")),
                // Штучне тестове значення для CSV-екранування, не реальний код валюти.
                new PurchaseOperation("TEST, \"special\"\nCURRENCY", 8.0, 1.0,
                        LocalDate.parse("2026-11-07")));
        Repository<ExchangeOperation> repository = new Repository<>();
        original.forEach(repository::add);
        Path output = temporaryDirectory.resolve("exchange.csv");

        CsvExporter.write(output, ExchangeOperation.class, repository.all());
        List<ExchangeOperation> restored = ExchangeCsvImporter.read(output);

        assertEquals(original, restored);
        assertEquals(original.size(), restored.size());
        for (int i = 0; i < original.size(); i++) {
            assertEquals(original.get(i).getClass(), restored.get(i).getClass());
            assertEquals(original.get(i).hashCode(), restored.get(i).hashCode());
            assertEquals(original.get(i).getCurrency(), restored.get(i).getCurrency());
            assertEquals(original.get(i).getAmount(), restored.get(i).getAmount());
            assertEquals(original.get(i).getRate(), restored.get(i).getRate());
            assertEquals(original.get(i).getDate(), restored.get(i).getDate());
            assertEquals(original.get(i).getKind(), restored.get(i).getKind());
        }

        assertTrue(restored.stream().anyMatch(PurchaseOperation.class::isInstance));
        assertTrue(restored.stream().anyMatch(SaleOperation.class::isInstance));
        assertNotEquals(original.get(0), original.get(1));

        ExchangeQueries originalQueries = new ExchangeQueries(original);
        ExchangeQueries restoredQueries = new ExchangeQueries(restored);
        for (ExchangeOperation operation : original) {
            assertEquals(operation,
                    restoredQueries.findByCurrencyAndDate(
                            operation.getCurrency(), operation.getDate()).orElseThrow());
            assertEquals(operation,
                    originalQueries.findByCurrencyAndDate(
                            operation.getCurrency(), operation.getDate()).orElseThrow());
        }
    }

    @Test
    void roundTripsTextContainingCsvSpecialCharactersWithGenericExporter() throws Exception {
        Path output = temporaryDirectory.resolve("text.csv");
        List<SpecialTextRecord> original = List.of(
                new SpecialTextRecord("кома, лапки \"такі\" і новий\nрядок"));

        CsvExporter.write(output, SpecialTextRecord.class, original);
        String content = java.nio.file.Files.readString(output);
        List<List<String>> parsed = CsvParser.parseDocument(content);

        assertEquals("кома, лапки \"такі\" і новий\nрядок", parsed.get(1).get(0));
    }

    private static final class SpecialTextRecord {
        @CsvColumn("текст")
        private final String text;

        private SpecialTextRecord(String text) {
            this.text = text;
        }
    }
}