package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class PolymorphismTest {

    @Test
    void polymorphicCollectionCalculatesDifferentValues() {
        List<ExchangeOperation> operations = List.of(
                new PurchaseOperation("USD", 100.0, 41.5),
                new SaleOperation("EUR", 50.0, 45.0)
        );
        assertEquals(4150.0, operations.get(0).uahValue(), 0.0001);
        assertEquals(-2250.0, operations.get(1).uahValue(), 0.0001);
    }

    @Test
    void polymorphicToStringContainsKind() {
        ExchangeOperation purchase = new PurchaseOperation("USD", 100.0, 41.5);
        ExchangeOperation sale = new SaleOperation("EUR", 50.0, 45.0);
        assertTrue(purchase.toString().contains("Купівля"));
        assertTrue(sale.toString().contains("Продаж"));
    }
}