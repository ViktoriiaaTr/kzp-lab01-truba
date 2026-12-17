"""Тести аналізу валютних операцій та спільного протоколу."""

from dataclasses import dataclass
from datetime import date

import pytest

from analysis import (
    DEFAULT_THRESHOLD,
    analyze_records,
    best_operation,
    filter_records,
    summarize_metrics,
)
from loader import load_records
from models import PurchaseOperation, SaleOperation


def _sample_operations() -> list[PurchaseOperation | SaleOperation]:
    return [
        PurchaseOperation("USD", 150, 40, date(2026, 12, 1)),
        SaleOperation("USD", 200, 41, date(2026, 12, 2)),
        PurchaseOperation("EUR", 120, 45, date(2026, 12, 3)),
        PurchaseOperation("GBP", 100, 52, date(2026, 12, 4)),
    ]


def test_filter_uses_strict_greater_than() -> None:
    """Операція із сумою, рівною порогу, не включається."""
    selected = filter_records(_sample_operations(), threshold=100.0)

    assert [operation.amount for operation in selected] == [150.0, 200.0, 120.0]


def test_analysis_calculates_turnover_and_largest_signed_value() -> None:
    """Аналіз агрегує валовий оборот і знаходить максимум зі знаком."""
    result = analyze_records(_sample_operations(), threshold=100.0)

    assert result.summary.currencies == ("EUR", "USD")
    assert dict(result.summary.turnover_by_currency) == {
        "EUR": 5400.0,
        "USD": 14200.0,
    }
    assert result.summary.total_uah_turnover == 19600.0
    assert result.largest_record is not None
    assert result.largest_record.currency == "USD"
    assert result.largest_record.kind == "PURCHASE"
    assert result.summary.largest_uah_equivalent == 6000.0


def test_empty_selection_has_zero_totals_and_no_largest_operation() -> None:
    """Порожня вибірка не спричиняє ділення на нуль або max без елементів."""
    records = [PurchaseOperation("USD", 100, 41, date(2026, 12, 1))]
    result = analyze_records(records, threshold=100.0)

    assert result.selected_records == ()
    assert result.summary.selected_count == 0
    assert result.summary.currencies == ()
    assert result.summary.turnover_by_currency == ()
    assert result.summary.total_uah_turnover == 0.0
    assert result.largest_record is None
    assert result.summary.largest_uah_equivalent is None


def test_default_threshold_is_100() -> None:
    """Типовий поріг відбору залишається сумісним із попередньою роботою."""
    assert DEFAULT_THRESHOLD == 100.0
    assert len(filter_records(_sample_operations())) == 3


def test_summarize_metrics_supports_args_kwargs_and_default() -> None:
    """Метрики можна вибирати через *args та підписувати через **kwargs."""
    result = summarize_metrics(
        _sample_operations(),
        "purchase_count",
        "sale_count",
        purchase_count="Купівлі",
        sale_count="Продажі",
    )

    assert result == {"Купівлі": 2, "Продажі": 1}
    assert summarize_metrics(_sample_operations()) == {"gross_uah_turnover": 19600.0}


def test_summarize_metrics_rejects_unknown_metric_and_duplicate() -> None:
    """Невідомі та повторені назви метрик відхиляються."""
    with pytest.raises(ValueError, match="Невідома метрика"):
        summarize_metrics(_sample_operations(), "unknown")
    with pytest.raises(ValueError, match="не може бути вказана двічі"):
        summarize_metrics(_sample_operations(), "purchase_count", "purchase_count")


def test_negative_or_non_finite_threshold_is_rejected() -> None:
    """Поріг має бути скінченним і невід'ємним."""
    with pytest.raises(ValueError, match="threshold"):
        filter_records(_sample_operations(), threshold=-1.0)
    with pytest.raises(ValueError, match="threshold"):
        filter_records(_sample_operations(), threshold=float("inf"))


def test_common_operation_uses_duck_typing_not_concrete_classes() -> None:
    """best_operation працює з будь-яким об'єктом, який має uah_value()."""

    @dataclass
    class ExternalOperation:
        """Імітує незалежний тип, який не успадковує ExchangeOperation."""

        value: float

        def uah_value(self) -> float:
            return self.value

    result = best_operation([ExternalOperation(3.0), ExternalOperation(8.0)])

    assert result == ExternalOperation(8.0)


def test_input_dataset_contains_at_least_six_rows_and_both_subtypes() -> None:
    """Контрольний CSV містить сім операцій обох підтипів."""
    from pathlib import Path

    data_path = Path(__file__).parents[1] / "data" / "input.csv"
    operations = load_records(data_path)

    assert len(operations) >= 6
    assert {operation.kind for operation in operations} == {"PURCHASE", "SALE"}
