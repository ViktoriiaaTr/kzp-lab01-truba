package ua.lpnu.kzp;

/**
 * Операція продажу валюти обмінним пунктом.
 */
public final class SaleOperation extends ExchangeOperation {

    public SaleOperation(String currency, double amount, double rate) {
        super(currency, amount, rate, OperationKind.SALE);
        validate(currency, amount, rate, OperationKind.SALE);
    }

    @Override
    public double uahValue() {
        return -getAmount() * getRate();
    }
}