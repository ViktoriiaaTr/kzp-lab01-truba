package ua.lpnu.kzp;

import java.time.LocalDate;

/** Операція купівлі валюти обмінним пунктом. */
public final class PurchaseOperation extends ExchangeOperation {

    /**
     * Створює операцію для старого коду, у якому дата ще не зберігалася.
     * Новий код повинен використовувати конструктор із LocalDate.
     */
    public PurchaseOperation(String currency, double amount, double rate) {
        this(currency, amount, rate, LEGACY_DATE);
    }

    /** Створює датовану операцію купівлі валюти. */
    public PurchaseOperation(String currency, double amount, double rate, LocalDate date) {
        super(currency, amount, rate, date, OperationKind.PURCHASE);
        validate(currency, amount, rate, date, OperationKind.PURCHASE);
    }

    /** @return додатний гривневий еквівалент купівлі */
    @Override
    public double uahValue() {
        return getAmount() * getRate();
    }
}