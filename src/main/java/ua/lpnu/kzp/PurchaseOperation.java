package ua.lpnu.kzp;

/**
 * Операція купівлі валюти обмінним пунктом.
 */
public final class PurchaseOperation extends ExchangeOperation {

    public PurchaseOperation(String currency, double amount, double rate) {
        super(currency, amount, rate, OperationKind.PURCHASE);
        validate(currency, amount, rate, OperationKind.PURCHASE);
    }

    @Override
    public double uahValue() {
        return getAmount() * getRate();
    }
}