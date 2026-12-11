"""Тести аналітичних функцій варіанта 23."""

from datetime import date

import pytest

from analysis import (
    DEFAULT_THRESHOLD,
    analyze_records,
    filter_records,
    summarize_metrics,
    uah_equivalent,
)
from loader import ExchangeRecord


def _record(
    currency: str,
    amount: float,
    rate: float,
    kind: str,
    day: int,
) -> ExchangeRecord:
    return {
        "currency": currency,
        "amount": amount,
        "rate": rate,
        "date": date(2026, 12, day),
        "kind": kind,
    }


def _sample_records() -> list[ExchangeRecord]:
    return [
        _record("USD", 150.0, 40.0, "PURCHASE", 1),
        _record("USD", 200.0, 41.0, "SALE", 2),
        _record("EUR", 120.0, 45.0, "PURCHASE", 3),
        _record("GBP", 100.0, 52.0, "PURCHASE", 4),
    ]


def test_filter_uses_strict_greater_than() -> None:
    """Запис із amount, рівним threshold, не повинен потрапити у вибірку."""
    selected = filter_records(_sample_records(), threshold=100.0)

    assert [item["amount"] for item in selected] == [150.0, 200.0, 120.0]


def test_uah_equivalent_respects_operation_sign() -> None:
    """PURCHASE повертає додатний, а SALE — від'ємний еквівалент."""
    purchase = _record("USD", 10.0, 40.0, "PURCHASE", 1)
    sale = _record("USD", 10.0, 40.0, "SALE", 2)

    assert uah_equivalent(purchase) == 400.0
    assert uah_equivalent(sale) == -400.0


def test_analysis_builds_set_turnover_and_total() -> None:
    """Перевіряє множину валют, словник обороту та загальну суму."""
    result = analyze_records(_sample_records(), threshold=100.0)

    assert result["currencies"] == {"USD", "EUR"}
    assert result["turnover_by_currency"] == {"EUR": 5400.0, "USD": 14200.0}
    assert result["total_uah_turnover"] == 19600.0


def test_analysis_finds_largest_signed_uah_equivalent() -> None:
    """Найбільше знакове значення вибирається, а не найбільша абсолютна сума."""
    result = analyze_records(_sample_records(), threshold=100.0)

    assert result["largest_record"] is not None
    assert result["largest_record"]["currency"] == "USD"
    assert result["largest_record"]["kind"] == "PURCHASE"
    assert result["largest_uah_equivalent"] == 6000.0


def test_empty_selection_has_zero_totals_and_no_largest_record() -> None:
    """Порожня вибірка не спричиняє помилку й має нульові підсумки."""
    records = [_record("USD", 100.0, 41.0, "PURCHASE", 1)]
    result = analyze_records(records, threshold=100.0)

    assert result["selected_records"] == []
    assert result["currencies"] == set()
    assert result["turnover_by_currency"] == {}
    assert result["total_uah_turnover"] == 0.0
    assert result["largest_record"] is None
    assert result["largest_uah_equivalent"] is None


def test_default_threshold_is_documented_and_applied() -> None:
    """Типове значення порога становить 100.0."""
    assert DEFAULT_THRESHOLD == 100.0
    assert len(filter_records(_sample_records())) == 3


def test_summarize_metrics_supports_args_kwargs_and_default() -> None:
    """Перевіряє *metrics, threshold за замовчуванням та іменовані мітки."""
    result = summarize_metrics(
        _sample_records(),
        "purchase_count",
        "sale_count",
        purchase_count="Купівлі",
        sale_count="Продажі",
    )

    assert result == {"Купівлі": 2, "Продажі": 1}


def test_summarize_metrics_rejects_unknown_metric() -> None:
    """Невідома метрика не повинна непомітно потрапляти у звіт."""
    with pytest.raises(ValueError, match="Невідома метрика"):
        summarize_metrics(_sample_records(), "unknown")


def test_summarize_metrics_rejects_label_without_metric() -> None:
    """Мітку можна задавати лише для метрики, яку запитано."""
    with pytest.raises(ValueError, match="Мітки можна задавати"):
        summarize_metrics(_sample_records(), "purchase_count", sale_count="Продажі")


def test_negative_or_non_finite_threshold_is_rejected() -> None:
    """Поріг має бути скінченним і невід'ємним."""
    with pytest.raises(ValueError, match="threshold"):
        filter_records(_sample_records(), threshold=-1.0)
    with pytest.raises(ValueError, match="threshold"):
        filter_records(_sample_records(), threshold=float("inf"))
