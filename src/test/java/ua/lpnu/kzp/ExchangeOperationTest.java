package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ExchangeOperationTest {

    @Test
    void createsPurchaseFromCsvWhenBuyIsTrue() {
        ExchangeOperation op = ExchangeOperation.fromCsv("USD;100.0;41.25;true");
        assertTrue(op instanceof PurchaseOperation);
        assertEquals(OperationKind.PURCHASE, op.getKind());
        assertEquals(4125.0, op.uahValue(), 0.0001);
    }

    @Test
    void createsSaleFromCsvWhenBuyIsFalse() {
        ExchangeOperation op = ExchangeOperation.fromCsv("EUR;50.0;44.10;false");
        assertTrue(op instanceof SaleOperation);
        assertEquals(OperationKind.SALE, op.getKind());
        assertEquals(-2205.0, op.uahValue(), 0.0001);
    }

    @Test
    void createsPurchaseFromFiveFieldCsv() {
        ExchangeOperation op = ExchangeOperation.fromCsv(
                "USD;100.0;41.25;2026-11-01;PURCHASE");
        assertTrue(op instanceof PurchaseOperation);
        assertEquals(java.time.LocalDate.parse("2026-11-01"), op.getDate());
        assertEquals(4125.0, op.uahValue(), 0.0001);
    }

    @Test
    void createsSaleFromFiveFieldCsv() {
        ExchangeOperation op = ExchangeOperation.fromCsv(
                "EUR;50.0;44.10;2026-11-02;SALE");
        assertTrue(op instanceof SaleOperation);
        assertEquals(java.time.LocalDate.parse("2026-11-02"), op.getDate());
        assertEquals(-2205.0, op.uahValue(), 0.0001);
    }

    @Test
    void rejectsInvalidDateAndOperationKind() {
        assertThrows(IllegalArgumentException.class,
                () -> ExchangeOperation.fromCsv("USD;10;41;2026-99-99;PURCHASE"));
        assertThrows(IllegalArgumentException.class,
                () -> ExchangeOperation.fromCsv("USD;10;41;2026-11-01;EXCHANGE"));
    }

    @Test
    void rejectsBlankCurrency() {
        assertThrows(IllegalArgumentException.class,
                () -> ExchangeOperation.fromCsv(" ;100;41.5;true"));
    }

    @Test
    void rejectsNegativeAmount() {
        assertThrows(IllegalArgumentException.class,
                () -> new PurchaseOperation("USD", -1.0, 41.5));
    }

    @Test
    void rejectsNegativeRate() {
        assertThrows(IllegalArgumentException.class,
                () -> new SaleOperation("USD", 100.0, -1.0));
    }

    @Test
    void rejectsNanAmount() {
        assertThrows(IllegalArgumentException.class,
                () -> new PurchaseOperation("USD", Double.NaN, 41.5));
    }

    @Test
    void rejectsInfiniteRate() {
        assertThrows(IllegalArgumentException.class,
                () -> new SaleOperation("USD", 100.0, Double.POSITIVE_INFINITY));
    }

    @Test
    void equalsAndHashCodeWorkForPurchase() {
        ExchangeOperation a = new PurchaseOperation("USD", 100.0, 41.5);
        ExchangeOperation b = new PurchaseOperation("USD", 100.0, 41.5);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void equalsAndHashCodeWorkForSale() {
        ExchangeOperation a = new SaleOperation("EUR", 50.0, 44.1);
        ExchangeOperation b = new SaleOperation("EUR", 50.0, 44.1);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void purchaseIsNotEqualToSaleWithSameFields() {
        ExchangeOperation purchase = new PurchaseOperation("USD", 100.0, 41.5);
        ExchangeOperation sale = new SaleOperation("USD", 100.0, 41.5);
        assertNotEquals(purchase, sale);
    }

    @Test
    void hashSetDoesNotKeepDuplicates() {
        Set<ExchangeOperation> set = new HashSet<>();
        set.add(new PurchaseOperation("USD", 100.0, 41.5));
        set.add(new PurchaseOperation("USD", 100.0, 41.5));
        set.add(new SaleOperation("USD", 100.0, 41.5));
        assertEquals(2, set.size());
    }
}