"""Аналітичні функції для записів обмінного пункту, варіант 23."""

from __future__ import annotations

import math
from typing import TypedDict

from loader import ExchangeRecord

DEFAULT_THRESHOLD = 100.0


class AnalysisResult(TypedDict):
    """Результат аналізу відібраних валютних операцій."""

    threshold: float
    selected_records: list[ExchangeRecord]
    currencies: set[str]
    turnover_by_currency: dict[str, float]
    total_uah_turnover: float
    largest_record: ExchangeRecord | None
    largest_uah_equivalent: float | None
    extra_metrics: dict[str, float | int]


def _validate_threshold(threshold: float) -> None:
    """Перевіряє, що поріг є скінченним невід'ємним числом."""
    if not math.isfinite(threshold) or threshold < 0:
        raise ValueError("threshold має бути скінченним невід'ємним числом")


def filter_records(
    records: list[ExchangeRecord], threshold: float = DEFAULT_THRESHOLD
) -> list[ExchangeRecord]:
    """Повертає лише записи, у яких amount строго більший за threshold."""
    _validate_threshold(threshold)
    return [record for record in records if record["amount"] > threshold]


def uah_equivalent(record: ExchangeRecord) -> float:
    """Повертає знаковий гривневий еквівалент однієї операції.

    PURCHASE має додатний знак, SALE — від'ємний. Це відповідає
    реалізації PurchaseOperation.uahValue() і SaleOperation.uahValue() у Java.
    """
    gross_value = record["amount"] * record["rate"]
    if record["kind"] == "PURCHASE":
        return gross_value
    if record["kind"] == "SALE":
        return -gross_value
    raise ValueError(f"Невідомий тип операції: {record['kind']}")


def summarize_metrics(
    records: list[ExchangeRecord],
    *metrics: str,
    threshold: float = DEFAULT_THRESHOLD,
    **labels: str,
) -> dict[str, float | int]:
    """Обчислює вибрані метрики; демонструє *args, **kwargs і типовий параметр.

    Доступні метрики: gross_uah_turnover, purchase_count та sale_count.
    Якщо метрики не передані, обчислюється gross_uah_turnover.
    """
    selected = filter_records(records, threshold)
    available_metrics = {
        "gross_uah_turnover": math.fsum(abs(uah_equivalent(item)) for item in selected),
        "purchase_count": sum(item["kind"] == "PURCHASE" for item in selected),
        "sale_count": sum(item["kind"] == "SALE" for item in selected),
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
    records: list[ExchangeRecord], threshold: float = DEFAULT_THRESHOLD
) -> AnalysisResult:
    """Обчислює всі показники варіанта 23 для записів понад заданий поріг."""
    selected = filter_records(records, threshold)

    currencies = {record["currency"] for record in selected}
    turnover_by_currency = {
        currency: math.fsum(
            abs(uah_equivalent(record))
            for record in selected
            if record["currency"] == currency
        )
        for currency in sorted(currencies)
    }

    total_uah_turnover = math.fsum(turnover_by_currency.values())

    if selected:
        largest_record = max(
            selected,
            key=lambda record: (
                uah_equivalent(record),
                -record["date"].toordinal(),
                record["currency"],
                record["kind"],
                record["amount"],
                record["rate"],
            ),
        )
        largest_uah_equivalent: float | None = uah_equivalent(largest_record)
    else:
        largest_record = None
        largest_uah_equivalent = None

    extra_metrics = summarize_metrics(
        records,
        "purchase_count",
        "sale_count",
        threshold=threshold,
        purchase_count="Кількість купівель",
        sale_count="Кількість продажів",
    )

    return {
        "threshold": threshold,
        "selected_records": selected,
        "currencies": currencies,
        "turnover_by_currency": turnover_by_currency,
        "total_uah_turnover": total_uah_turnover,
        "largest_record": largest_record,
        "largest_uah_equivalent": largest_uah_equivalent,
        "extra_metrics": extra_metrics,
    }
