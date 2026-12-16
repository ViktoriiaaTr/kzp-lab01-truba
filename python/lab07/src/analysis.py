"""Поліморфний аналіз об'єктів валютних операцій."""

from __future__ import annotations

import math
from collections.abc import Iterable

from models import (
    AnalysisResult,
    ExchangeOperation,
    ExchangeSummary,
    HasUahValue,
)

DEFAULT_THRESHOLD = 100.0


def _validate_threshold(threshold: float) -> None:
    """Перевіряє, що поріг є скінченним невід'ємним числом."""
    if not math.isfinite(threshold) or threshold < 0:
        raise ValueError("threshold має бути скінченним невід'ємним числом")


def filter_records(
    records: Iterable[ExchangeOperation], threshold: float = DEFAULT_THRESHOLD
) -> list[ExchangeOperation]:
    """Повертає операції, у яких amount строго більший за threshold."""
    _validate_threshold(threshold)
    return [record for record in records if record.amount > threshold]


def best_operation(operations: Iterable[HasUahValue]) -> HasUahValue | None:
    """Повертає операцію з найбільшим знаковим uah_value без перевірки класу."""
    return max(operations, key=lambda operation: operation.uah_value(), default=None)


def summarize_metrics(
    records: Iterable[ExchangeOperation],
    *metrics: str,
    threshold: float = DEFAULT_THRESHOLD,
    **labels: str,
) -> dict[str, float | int]:
    """Обчислює запитані метрики, підтримуючи *args, **kwargs і поріг.

    Доступні метрики: gross_uah_turnover, purchase_count і sale_count.
    Якщо назви метрик не передані, обчислюється gross_uah_turnover.
    """
    selected = filter_records(records, threshold)
    available_metrics: dict[str, float | int] = {
        "gross_uah_turnover": math.fsum(
            abs(operation.uah_value()) for operation in selected
        ),
        "purchase_count": sum(operation.kind == "PURCHASE" for operation in selected),
        "sale_count": sum(operation.kind == "SALE" for operation in selected),
    }

    requested_metrics = metrics or ("gross_uah_turnover",)
    if len(requested_metrics) != len(set(requested_metrics)):
        raise ValueError("Одна й та сама метрика не може бути вказана двічі")

    unknown_metrics = sorted(set(requested_metrics) - set(available_metrics))
    if unknown_metrics:
        raise ValueError(f"Невідома метрика: {', '.join(unknown_metrics)}")

    unused_labels = sorted(set(labels) - set(requested_metrics))
    if unused_labels:
        raise ValueError(
            "Мітки можна задавати лише для вибраних метрик: " + ", ".join(unused_labels)
        )
    if any(not label.strip() for label in labels.values()):
        raise ValueError("Назва метрики не може бути порожньою")

    return {
        labels.get(metric, metric): available_metrics[metric]
        for metric in requested_metrics
    }


def analyze_records(
    records: Iterable[ExchangeOperation], threshold: float = DEFAULT_THRESHOLD
) -> AnalysisResult:
    """Обчислює показники варіанта 23 для об'єктів валютних операцій."""
    selected = filter_records(records, threshold)
    currencies = tuple(sorted({operation.currency for operation in selected}))

    turnover_by_currency = tuple(
        (
            currency,
            math.fsum(
                abs(operation.uah_value())
                for operation in selected
                if operation.currency == currency
            ),
        )
        for currency in currencies
    )
    total_uah_turnover = math.fsum(value for _, value in turnover_by_currency)

    largest_record = max(
        selected,
        key=lambda operation: (
            operation.uah_value(),
            -operation.operation_date.toordinal(),
            operation.currency,
            operation.kind,
            operation.amount,
            operation.rate,
        ),
        default=None,
    )
    largest_uah_equivalent = (
        largest_record.uah_value() if largest_record is not None else None
    )

    purchase_count = sum(operation.kind == "PURCHASE" for operation in selected)
    sale_count = sum(operation.kind == "SALE" for operation in selected)
    summary = ExchangeSummary(
        threshold=threshold,
        selected_count=len(selected),
        currencies=currencies,
        turnover_by_currency=turnover_by_currency,
        total_uah_turnover=total_uah_turnover,
        largest_uah_equivalent=largest_uah_equivalent,
        purchase_count=purchase_count,
        sale_count=sale_count,
    )
    return AnalysisResult(
        selected_records=tuple(selected),
        largest_record=largest_record,
        summary=summary,
    )
