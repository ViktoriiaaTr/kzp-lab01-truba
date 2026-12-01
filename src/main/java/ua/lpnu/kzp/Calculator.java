package ua.lpnu.kzp;

import java.util.List;
import java.util.Objects;

/** Обчислює чотири базові показники валютних операцій засобами Stream API. */
public final class Calculator {

    private Calculator() {
    }

    /**
     * Обчислює кількість записів, валовий гривневий еквівалент,
     * середній курс та кількість операцій купівлі.
     *
     * @param records коректні операції
     * @return незмінний набір базових показників
     */
    public static ExchangeSummary calculate(List<ExchangeOperation> records) {
        Objects.requireNonNull(records, "Список операцій не може бути null");

        int validCount = records.size();
        if (validCount == 0) {
            return new ExchangeSummary(0, 0.0, 0.0, 0);
        }

        double totalEquivalent = records.stream()
                .mapToDouble(operation -> Math.abs(operation.uahValue()))
                .sum();
        double averageRate = records.stream()
                .mapToDouble(ExchangeOperation::getRate)
                .average()
                .orElse(0.0);
        int buyCount = Math.toIntExact(records.stream()
                .filter(operation -> operation.getKind() == OperationKind.PURCHASE)
                .count());

        return new ExchangeSummary(validCount, totalEquivalent, averageRate, buyCount);
    }
}