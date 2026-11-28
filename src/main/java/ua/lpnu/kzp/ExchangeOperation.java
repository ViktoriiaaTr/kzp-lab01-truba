package ua.lpnu.kzp;

import java.util.Locale;
import java.util.Objects;

/**
 * Базовий тип для валютної операції обмінного пункту.
 * Містить спільні поля, спільну валідацію та фабричний метод.
 */
public abstract class ExchangeOperation {

    private final String currency;
    private final double amount;
    private final double rate;
    private final OperationKind kind;

    /**
     * Ініціалізує спільні поля. Не виконує валідації і не кидає винятків,
     * щоб уникнути попередження SpotBugs CT_CONSTRUCTOR_THROW.
     * Валідацію виконують final-підтипи через {@link #validate}.
     */
    protected ExchangeOperation(String currency, double amount, double rate, OperationKind kind) {
        this.currency = currency;
        this.amount = amount;
        this.rate = rate;
        this.kind = kind;
    }

    /**
     * Перевіряє спільні інваріанти валютної операції.
     * Викликається підтипами після {@code super(...)}.
     *
     * @throws IllegalArgumentException якщо якийсь інваріант порушено
     */
    protected static void validate(String currency, double amount, double rate, OperationKind kind) {
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("Валюта не може бути порожньою або null");
        }
        if (amount < 0 || !Double.isFinite(amount)) {
            throw new IllegalArgumentException("Сума має бути скінченною і не від'ємною");
        }
        if (rate < 0 || !Double.isFinite(rate)) {
            throw new IllegalArgumentException("Курс має бути скінченним і не від'ємним");
        }
        if (kind == null) {
            throw new IllegalArgumentException("Тип операції не може бути null");
        }
    }

    /**
     * Створює об'єкт операції з CSV-рядка формату {@code currency;amount;rate;buy}.
     *
     * @param line рядок CSV
     * @return відповідний підтип {@code ExchangeOperation}
     * @throws IllegalArgumentException якщо рядок некоректний
     */
    public static ExchangeOperation fromCsv(String line) {
        Objects.requireNonNull(line, "Рядок не може бути null");
        String[] fields = line.split(";", -1);
        if (fields.length != 4) {
            throw new IllegalArgumentException("Очікується 4 поля");
        }
        try {
            String currency = fields[0].trim();
            double amount = Double.parseDouble(fields[1].trim());
            double rate = Double.parseDouble(fields[2].trim());
            String buyText = fields[3].trim();
            boolean buy;
            if ("true".equalsIgnoreCase(buyText)) {
                buy = true;
            } else if ("false".equalsIgnoreCase(buyText)) {
                buy = false;
            } else {
                throw new IllegalArgumentException("Поле 'buy' має бути 'true' або 'false'");
            }
            return buy
                    ? new PurchaseOperation(currency, amount, rate)
                    : new SaleOperation(currency, amount, rate);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Числове поле має помилковий формат", exception);
        }
    }

    public String getCurrency() {
        return currency;
    }

    public double getAmount() {
        return amount;
    }

    public double getRate() {
        return rate;
    }

    public OperationKind getKind() {
        return kind;
    }

    /**
     * Обчислює гривневий еквівалент операції з урахуванням її напрямку.
     *
     * @return гривневий еквівалент
     */
    public abstract double uahValue();

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        ExchangeOperation that = (ExchangeOperation) other;
        return Double.compare(that.amount, amount) == 0
                && Double.compare(that.rate, rate) == 0
                && Objects.equals(currency, that.currency)
                && kind == that.kind;
    }

    @Override
    public int hashCode() {
        return Objects.hash(currency, amount, rate, kind);
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT,
                "%s: %.2f за курсом %.2f, %s",
                currency, amount, rate, kind.getDisplayName());
    }
}