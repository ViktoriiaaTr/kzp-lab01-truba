package ua.lpnu.kzp;

/**
 * Напрямок валютної операції в обмінному пункті.
 */
public enum OperationKind {
    PURCHASE("Купівля"),
    SALE("Продаж");

    private final String displayName;

    OperationKind(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}