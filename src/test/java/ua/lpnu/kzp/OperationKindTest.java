package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class OperationKindTest {

    @Test
    void displayNamesAreCorrect() {
        assertEquals("Купівля", OperationKind.PURCHASE.getDisplayName());
        assertEquals("Продаж", OperationKind.SALE.getDisplayName());
    }

    @Test
    void enumComparisonUsesIdentity() {
        assertEquals(OperationKind.PURCHASE, OperationKind.valueOf("PURCHASE"));
    }
}