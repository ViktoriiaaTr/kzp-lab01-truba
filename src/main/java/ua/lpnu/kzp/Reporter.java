package ua.lpnu.kzp;

import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** Формує консольний і файловий звіт про обробку валютних операцій. */
public final class Reporter {

    private Reporter() {
    }

    /** Формує попередню частину звіту, зберігаючи формат базових показників. */
    public static String formatReport(ExchangeSummary stats, List<String> errors) {
        StringBuilder builder = new StringBuilder();
        builder.append(String.format(Locale.ROOT, "Коректних записів: %d%n", stats.validCount()));
        builder.append(String.format(Locale.ROOT,
                "Сумарний еквівалент: %.2f грн%n", stats.totalEquivalent()));
        builder.append(String.format(Locale.ROOT, "Середній курс: %.2f%n", stats.averageRate()));
        builder.append(String.format(Locale.ROOT, "Операцій купівлі: %d%n", stats.buyCount()));
        builder.append(String.format(Locale.ROOT, "Помилок: %d%n", errors.size()));
        builder.append(errors.stream()
                .map(error -> error + System.lineSeparator())
                .collect(Collectors.joining()));
        return builder.toString();
    }

    /** Формує повний звіт: базові показники та результати п'яти запитів Stream API. */
    public static String formatReport(
            ExchangeSummary stats,
            List<String> errors,
            ExchangeQueries queries,
            double threshold) {
        StringBuilder builder = new StringBuilder(formatReport(stats, errors));
        builder.append(System.lineSeparator()).append("----- Запити Stream API -----")
                .append(System.lineSeparator());

        List<ExchangeOperation> filtered = queries.filterByAmountGreaterThan(threshold);
        builder.append(String.format(Locale.ROOT,
                "1. Операції з сумою понад %.2f: %d%n", threshold, filtered.size()));
        builder.append(filtered.stream()
                .map(operation -> "   " + operation + System.lineSeparator())
                .collect(Collectors.joining()));

        builder.append("2. Валюти: ")
                .append(queries.mapCurrencies())
                .append(System.lineSeparator());

        Map<String, Double> turnover = queries.turnoverByCurrency();
        String turnoverText = turnover.entrySet().stream()
                .map(entry -> String.format(Locale.ROOT, "%s=%.2f грн",
                        entry.getKey(), entry.getValue()))
                .collect(Collectors.joining(", ", "{", "}"));
        builder.append("3. Оборот за валютою: ")
                .append(turnoverText).append(System.lineSeparator());

        DoubleSummaryStatistics amountStats = queries.amountStatistics();
        builder.append("4. Статистика поля amount:").append(System.lineSeparator());
        if (amountStats.getCount() == 0) {
            builder.append("   Даних немає (порожня колекція).")
                    .append(System.lineSeparator());
        } else {
            builder.append(String.format(Locale.ROOT,
                    "   count=%d, min=%.2f, max=%.2f, sum=%.2f, average=%.2f%n",
                    amountStats.getCount(), amountStats.getMin(), amountStats.getMax(),
                    amountStats.getSum(), amountStats.getAverage()));
        }

        List<ExchangeOperation> topFive = queries.topByUahEquivalent(5);
        builder.append("5. Top-5 за гривневим еквівалентом uahValue():")
                .append(System.lineSeparator());
        if (topFive.isEmpty()) {
            builder.append("   Операцій немає.").append(System.lineSeparator());
        } else {
            builder.append(topFive.stream()
                    .map(operation -> "   " + operation + System.lineSeparator())
                    .collect(Collectors.joining()));
        }

        return builder.toString();
    }
}