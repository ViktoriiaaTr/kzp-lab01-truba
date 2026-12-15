package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Перевіряє п'ять Stream-запитів і Optional-пошук для варіанта 23. */
class ExchangeQueriesTest {

    private List<ExchangeOperation> operations;
    private ExchangeQueries queries;

    @BeforeEach
    void setUp() {
        operations = new ArrayList<>(List.of(
                new PurchaseOperation("USD", 100.00, 41.50, LocalDate.parse("2026-11-01")),
                new SaleOperation("EUR", 50.00, 45.00, LocalDate.parse("2026-11-02")),
                new PurchaseOperation("UAH", 200.00, 1.00, LocalDate.parse("2026-11-03")),
                new PurchaseOperation("USD", 150.00, 41.20, LocalDate.parse("2026-11-04")),
                new PurchaseOperation("EUR", 100.00, 44.90, LocalDate.parse("2026-11-04")),
                new PurchaseOperation("USD", 150.00, 41.20, LocalDate.parse("2026-11-05")),
                new SaleOperation("USD", 125.00, 40.00, LocalDate.parse("2026-11-04"))
        ));
        queries = new ExchangeQueries(operations);
    }

    @Test
    void filtersOnlyAmountsStrictlyGreaterThanThreshold() {
        assertEquals(List.of(operations.get(2), operations.get(3),
                        operations.get(5), operations.get(6)),
                queries.filterByAmountGreaterThan(100.00));
        assertTrue(new ExchangeQueries(List.of()).filterByAmountGreaterThan(100.00).isEmpty());
    }

    @Test
    void mapsCurrenciesAndPreservesDuplicatesAndEncounterOrder() {
        assertEquals(List.of("USD", "EUR", "UAH"), queries.mapCurrencies());
    }

    @Test
    void groupsAbsoluteTurnoverByCurrency() {
        Map<String, Double> turnover = queries.turnoverByCurrency();
        assertEquals(21_510.00, turnover.get("USD"), 0.0001);
        assertEquals(6_740.00, turnover.get("EUR"), 0.0001);
        assertEquals(200.00, turnover.get("UAH"), 0.0001);
        assertTrue(new ExchangeQueries(List.of()).turnoverByCurrency().isEmpty());
    }

    @Test
    void summarizesAmountField() {
        var statistics = queries.amountStatistics();
        assertEquals(7, statistics.getCount());
        assertEquals(50.00, statistics.getMin(), 0.0001);
        assertEquals(200.00, statistics.getMax(), 0.0001);
        assertEquals(875.00, statistics.getSum(), 0.0001);
        assertEquals(125.00, statistics.getAverage(), 0.0001);
    }

    @Test
    void emptyStatisticsHaveDocumentedValues() {
        var statistics = new ExchangeQueries(List.of()).amountStatistics();
        assertEquals(0, statistics.getCount());
        assertEquals(0.0, statistics.getSum(), 0.0001);
        assertEquals(0.0, statistics.getAverage(), 0.0001);
        assertTrue(Double.isInfinite(statistics.getMin()) && statistics.getMin() > 0);
        assertTrue(Double.isInfinite(statistics.getMax()) && statistics.getMax() < 0);
    }

    @Test
    void sortsTopFiveByEquivalentDescendingThenDateAscending() {
        List<ExchangeOperation> topFive = queries.topByUahEquivalent(5);
        assertEquals(5, topFive.size());
        assertEquals(operations.get(3), topFive.get(0));
        assertEquals(operations.get(5), topFive.get(1));
        assertEquals(operations.get(4), topFive.get(2));
        assertEquals(operations.get(0), topFive.get(3));
        assertEquals(operations.get(2), topFive.get(4));
    }

    @Test
    void topNHandlesZeroLargeAndNegativeLimits() {
        assertTrue(queries.topByUahEquivalent(0).isEmpty());
        assertEquals(operations.size(), queries.topByUahEquivalent(100).size());
        assertThrows(IllegalArgumentException.class, () -> queries.topByUahEquivalent(-1));
    }

    @Test
    void findsFirstOperationByCurrencyAndDate() {
        Optional<ExchangeOperation> found = queries.findByCurrencyAndDate(
                "USD", LocalDate.parse("2026-11-04"));
        assertTrue(found.isPresent());
        assertEquals(operations.get(3), found.orElseThrow());
    }

    @Test
    void returnsEmptyWhenCurrencyAndDateDoNotExist() {
        assertFalse(queries.findByCurrencyAndDate(
                "GBP", LocalDate.parse("2026-11-30")).isPresent());
    }

    @Test
    void queryMethodsDoNotMutateInputCollection() {
        List<ExchangeOperation> before = List.copyOf(operations);
        queries.filterByAmountGreaterThan(100.0);
        queries.mapCurrencies();
        queries.turnoverByCurrency();
        queries.amountStatistics();
        queries.topByUahEquivalent(5);
        queries.findByCurrencyAndDate("USD", LocalDate.parse("2026-11-01"));
        assertEquals(before, operations);
    }
}