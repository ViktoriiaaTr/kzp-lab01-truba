package ua.lpnu.kzp;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Базовий тип валютної операції обмінного пункту.
 * Містить спільні поля, правила валідації та фабричний метод CSV.
 */
public abstract class ExchangeOperation {

    /** Службове значення дати для сумісності зі старими чотирипольовими CSV-записами. */
    static final LocalDate LEGACY_DATE = LocalDate.MIN;

    @CsvColumn("валюта")
    private final String currency;

    @CsvColumn("сума")
    private final double amount;

    @CsvColumn("курс")
    private final double rate;

    @CsvColumn("дата")
    private final LocalDate date;

    @CsvColumn("вид")
    private final OperationKind kind;

    private static final Set<String> CSV_COLUMNS = Set.of(
            "валюта", "сума", "курс", "дата", "вид");

    /**
     * Ініціалізує поля базового класу. Валідацію виконують final-підтипи
     * після виклику конструктора, щоб не кидати винятки з конструктора базового класу.
     *
     * @param currency код валюти
     * @param amount сума операції
     * @param rate курс обміну
     * @param date дата операції
     * @param kind тип операції
     */
    protected ExchangeOperation(
            String currency, double amount, double rate, LocalDate date, OperationKind kind) {
        this.currency = currency;
        this.amount = amount;
        this.rate = rate;
        this.date = date;
        this.kind = kind;
    }

    /**
     * Перевіряє спільні інваріанти валютної операції.
     *
     * @throws IllegalArgumentException якщо якесь поле некоректне
     */
    protected static void validate(
            String currency, double amount, double rate, LocalDate date, OperationKind kind) {
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("Валюта не може бути порожньою або null");
        }
        if (amount < 0 || !Double.isFinite(amount)) {
            throw new IllegalArgumentException("Сума має бути скінченною і не від'ємною");
        }
        if (rate < 0 || !Double.isFinite(rate)) {
            throw new IllegalArgumentException("Курс має бути скінченним і не від'ємним");
        }
        if (date == null) {
            throw new IllegalArgumentException("Дата операції не може бути null");
        }
        if (kind == null) {
            throw new IllegalArgumentException("Тип операції не може бути null");
        }
    }

    /**
     * Створює об'єкт із CSV-рядка.
     * Канонічний формат ЛР4: currency;amount;rate;date;type.
     * Для сумісності зі старими даними також підтримується формат
     * currency;amount;rate;buy, де дата позначається службовим значенням LEGACY_DATE.
     *
     * @param line рядок CSV
     * @return відповідний підтип ExchangeOperation
     * @throws IllegalArgumentException якщо рядок некоректний
     */
    public static ExchangeOperation fromCsv(String line) {
        Objects.requireNonNull(line, "Рядок не може бути null");
        String[] fields = line.split(";", -1);

        if (fields.length == 4) {
            return fromLegacyCsv(fields);
        }
        if (fields.length != 5) {
            throw new IllegalArgumentException("Очікується 5 полів: currency;amount;rate;date;type");
        }

        String currency = fields[0].trim();
        double amount = parseDouble(fields[1], "amount");
        double rate = parseDouble(fields[2], "rate");
        LocalDate date;
        try {
            date = LocalDate.parse(fields[3].trim());
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Поле date має бути у форматі YYYY-MM-DD", exception);
        }

        OperationKind kind = parseKind(fields[4]);
        return create(currency, amount, rate, date, kind);
    }

    /**
     * Відновлює валютну операцію з одного логічного CSV-запису.
     * Заголовок використовується для зіставлення значень, тому порядок колонок
     * може відрізнятися від порядку, який використовує експортер.
     *
     * @param headers назви CSV-стовпців із першого запису документа
     * @param values значення одного CSV-запису
     * @return відповідний поліморфний підтип купівлі або продажу
     * @throws DataStorageException якщо заголовок, кількість полів або значення некоректні
     */
    
public static ExchangeOperation fromCsvFields(
        List<String> headers, List<String> values) throws DataStorageException {
    if (headers == null || values == null) {
        throw new DataStorageException("Заголовок і значення CSV не можуть бути null");
    }
    if (headers.size() != values.size()) {
        throw new DataStorageException("Кількість значень не відповідає заголовку CSV");
    }

    Map<String, Integer> positions = new HashMap<>();
    for (int i = 0; i < headers.size(); i++) {
        String header = headers.get(i);
        if (header == null || positions.putIfAbsent(header, i) != null) {
            throw new DataStorageException(
                    "CSV містить порожню або повторювану назву стовпця");
        }
    }

    if (headers.size() != CSV_COLUMNS.size()
            || !positions.keySet().equals(CSV_COLUMNS)) {
        throw new DataStorageException(
                "Очікуються стовпці: " + CSV_COLUMNS + "; отримано: " + headers);
    }

    String currency = values.get(positions.get("валюта"));
    String amountValue = values.get(positions.get("сума"));
    String rateValue = values.get(positions.get("курс"));
    String dateValue = values.get(positions.get("дата"));
    String kindValue = values.get(positions.get("вид"));

    if (currency == null || amountValue == null || rateValue == null
            || dateValue == null || kindValue == null) {
        throw new DataStorageException(
                "CSV-запис містить відсутнє значення");
    }

    try {
        double amount = Double.parseDouble(amountValue.trim());
        double rate = Double.parseDouble(rateValue.trim());
        LocalDate date = LocalDate.parse(dateValue.trim());
        OperationKind kind = OperationKind.valueOf(
                kindValue.trim().toUpperCase(Locale.ROOT));

        return create(currency, amount, rate, date, kind);
    } catch (NumberFormatException exception) {
        throw new DataStorageException(
                "Поле сума або курс має містити коректне число", exception);
    } catch (DateTimeParseException exception) {
        throw new DataStorageException(
                "Поле дата має бути у форматі YYYY-MM-DD", exception);
    } catch (IllegalArgumentException exception) {
        throw new DataStorageException(
                "Некоректне значення валютної операції", exception);
    }
}

    private static ExchangeOperation fromLegacyCsv(String[] fields) {
        String currency = fields[0].trim();
        double amount = parseDouble(fields[1], "amount");
        double rate = parseDouble(fields[2], "rate");
        String buyText = fields[3].trim();

        if ("true".equalsIgnoreCase(buyText)) {
            return new PurchaseOperation(currency, amount, rate, LEGACY_DATE);
        }
        if ("false".equalsIgnoreCase(buyText)) {
            return new SaleOperation(currency, amount, rate, LEGACY_DATE);
        }
        throw new IllegalArgumentException("Старе поле buy має бути true або false");
    }

    private static double parseDouble(String value, String fieldName) {
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Поле " + fieldName + " має містити число", exception);
        }
    }

    private static OperationKind parseKind(String value) {
        try {
            return OperationKind.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Поле type має бути PURCHASE або SALE", exception);
        }
    }

    private static ExchangeOperation create(
            String currency, double amount, double rate, LocalDate date, OperationKind kind) {
        return switch (kind) {
            case PURCHASE -> new PurchaseOperation(currency, amount, rate, date);
            case SALE -> new SaleOperation(currency, amount, rate, date);
        };
    }

    /** @return код валюти */
    public String getCurrency() {
        return currency;
    }

    /** @return сума операції */
    public double getAmount() {
        return amount;
    }

    /** @return курс обміну */
    public double getRate() {
        return rate;
    }

    /** @return дата операції; для старих записів може бути LEGACY_DATE */
    public LocalDate getDate() {
        return date;
    }

    /** @return тип операції */
    public OperationKind getKind() {
        return kind;
    }

    /**
     * Обчислює гривневий еквівалент з урахуванням напряму операції.
     *
     * @return додатний еквівалент для купівлі або від'ємний для продажу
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
                && Objects.equals(date, that.date)
                && kind == that.kind;
    }

    @Override
    public int hashCode() {
        return Objects.hash(currency, amount, rate, date, kind);
    }

    @Override
    public String toString() {
        String dateText = LEGACY_DATE.equals(date) ? "дату не вказано (legacy)" : date.toString();
        return String.format(Locale.ROOT,
                "%s: %.2f за курсом %.2f, %s, дата: %s",
                currency, amount, rate, kind.getDisplayName(), dateText);
    }
}