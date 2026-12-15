package ua.lpnu.kzp;

import java.time.LocalDate;

/** Операція продажу валюти обмінним пунктом. */
public final class SaleOperation extends ExchangeOperation {

    /**
     * Створює операцію для старого коду, у якому дата ще не зберігалася.
     * Новий код повинен використовувати конструктор із LocalDate.
     */
    public SaleOperation(String currency, double amount, double rate) {
        this(currency, amount, rate, LEGACY_DATE);
    }

    /** Створює датовану операцію продажу валюти. */
    public SaleOperation(String currency, double amount, double rate, LocalDate date) {
        super(currency, amount, rate, date, OperationKind.SALE);
        validate(currency, amount, rate, date, OperationKind.SALE);
    }

    /** @return від'ємний гривневий еквівалент продажу */
    @Override
    public double uahValue() {
        return -getAmount() * getRate();
    }
}