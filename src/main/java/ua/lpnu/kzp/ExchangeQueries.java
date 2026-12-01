package ua.lpnu.kzp;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Виконує незалежні декларативні запити до колекції валютних операцій.
 * Клас зберігає захисну незмінну копію початкового списку.
 */
public final class ExchangeQueries {

    private final List<ExchangeOperation> operations;

    /**
     * Створює набір запитів для заданої колекції операцій.
     *
     * @param operations вхідні операції
     */
    public ExchangeQueries(List<ExchangeOperation> operations) {
        this.operations = List.copyOf(
                Objects.requireNonNull(operations, "Список операцій не може бути null"));
    }

    /** Повертає операції, сума яких строго більша за заданий поріг. */
    public List<ExchangeOperation> filterByAmountGreaterThan(double threshold) {
        if (!Double.isFinite(threshold)) {
            throw new IllegalArgumentException("Поріг має бути скінченним числом");
        }
        return operations.stream()
                .filter(operation -> operation.getAmount() > threshold)
                .toList();
    }

    /** Повертає валюти в початковому порядку; повторення видаляються. */
    public List<String> mapCurrencies() {
        return operations.stream()
                .map(ExchangeOperation::getCurrency)
                .distinct()
                .toList();
    }

    /**
     * Повертає валовий гривневий оборот окремо для кожної валюти.
     * Купівля та продаж додаються за абсолютним гривневим еквівалентом.
     */
    public Map<String, Double> turnoverByCurrency() {
        return operations.stream()
                .collect(Collectors.groupingBy(
                        ExchangeOperation::getCurrency,
                        TreeMap::new,
                        Collectors.summingDouble(operation -> Math.abs(operation.uahValue()))));
    }

    /** Повертає зведену статистику поля amount. */
    public DoubleSummaryStatistics amountStatistics() {
        return operations.stream()
                .collect(Collectors.summarizingDouble(ExchangeOperation::getAmount));
    }

    /**
     * Повертає перші N операцій за гривневим еквівалентом uahValue() за спаданням,
     * а за рівності — за датою за зростанням.
     *
     * @param limit максимальна кількість операцій
     * @return незмінний список top-N
     * @throws IllegalArgumentException якщо limit від'ємний
     */
    public List<ExchangeOperation> topByUahEquivalent(int limit) {
        if (limit < 0) {
            throw new IllegalArgumentException("Кількість top-N не може бути від'ємною");
        }

        Comparator<ExchangeOperation> byEquivalentDescending = Comparator
                .comparingDouble(ExchangeOperation::uahValue)
                .reversed()
                .thenComparing(ExchangeOperation::getDate);

        return operations.stream()
                .sorted(byEquivalentDescending)
                .limit(limit)
                .toList();
    }

    /**
     * Шукає першу операцію за складеним ключем «валюта + дата».
     *
     * @param currency код валюти
     * @param date дата операції
     * @return Optional із першою знайденою операцією або Optional.empty()
     */
    public Optional<ExchangeOperation> findByCurrencyAndDate(String currency, LocalDate date) {
        Objects.requireNonNull(currency, "Валюта для пошуку не може бути null");
        Objects.requireNonNull(date, "Дата для пошуку не може бути null");
        if (currency.isBlank()) {
            throw new IllegalArgumentException("Валюта для пошуку не може бути порожньою");
        }

        return operations.stream()
                .filter(operation -> operation.getCurrency().equals(currency)
                        && operation.getDate().equals(date))
                .findFirst();
    }
}