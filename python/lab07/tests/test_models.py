"""Тести властивостей, рівності, dataclass і поліморфних підтипів."""

from dataclasses import FrozenInstanceError, replace
from datetime import date

import pytest

from models import (
    ExchangeOperation,
    ExchangeSummary,
    PurchaseOperation,
    SaleOperation,
)


def test_base_class_is_abstract() -> None:
    """Базовий клас не створює операцію без реалізації uah_value()."""
    with pytest.raises(TypeError):
        ExchangeOperation("USD", 10, 40, date(2026, 12, 1))


def test_purchase_and_sale_have_different_signed_uah_values() -> None:
    """Купівля має додатний, продаж — від'ємний гривневий еквівалент."""
    operation_date = date(2026, 12, 1)
    purchase = PurchaseOperation("USD", 10, 40, operation_date)
    sale = SaleOperation("USD", 10, 40, operation_date)

    assert purchase.uah_value() == 400.0
    assert sale.uah_value() == -400.0


def test_amount_and_rate_properties_accept_zero_boundary() -> None:
    """Нуль є допустимою нижньою межею для суми та курсу."""
    operation = PurchaseOperation("USD", 1, 1, date(2026, 12, 1))

    operation.amount = 0
    operation.rate = 0

    assert operation.amount == 0.0
    assert operation.rate == 0.0
    assert operation.uah_value() == 0.0


@pytest.mark.parametrize("value", [-0.01, float("nan"), float("inf"), -float("inf")])
def test_amount_setter_rejects_negative_or_non_finite_values(value: float) -> None:
    """Setter amount відхиляє від'ємні та нескінченні значення."""
    operation = PurchaseOperation("USD", 1, 1, date(2026, 12, 1))

    with pytest.raises(ValueError, match="Сума має бути скінченним"):
        operation.amount = value


@pytest.mark.parametrize("value", [-0.01, float("nan"), float("inf")])
def test_rate_setter_rejects_negative_or_non_finite_values(value: float) -> None:
    """Setter rate відхиляє від'ємні та нескінченні значення."""
    operation = PurchaseOperation("USD", 1, 1, date(2026, 12, 1))

    with pytest.raises(ValueError, match="Курс має бути скінченним"):
        operation.rate = value


def test_currency_property_rejects_empty_text() -> None:
    """Властивість currency не дозволяє порожній код валюти."""
    operation = PurchaseOperation("USD", 1, 1, date(2026, 12, 1))

    with pytest.raises(ValueError, match="Валюта не може бути порожньою"):
        operation.currency = "   "


def test_duplicate_values_are_equal_and_different_subtypes_are_not() -> None:
    """Два однакові об'єкти одного типу рівні, купівля й продаж — ні."""
    operation_date = date(2026, 12, 1)
    first = PurchaseOperation("USD", 125, 41.5, operation_date)
    duplicate = PurchaseOperation("USD", 125, 41.5, operation_date)
    sale = SaleOperation("USD", 125, 41.5, operation_date)

    assert first == duplicate
    assert first != sale
    assert first != object()


def test_string_and_repr_are_readable_and_diagnostic() -> None:
    """__str__ призначений користувачу, __repr__ — налагодженню."""
    operation = PurchaseOperation("USD", 125, 41.5, date(2026, 12, 1))

    assert "PURCHASE" in str(operation)
    assert "PurchaseOperation" in repr(operation)
    assert "amount=125.0" in repr(operation)


def test_exchange_summary_is_a_frozen_dataclass() -> None:
    """Підсумок є dataclass і не дозволяє змінювати поля після створення."""
    summary = ExchangeSummary(
        threshold=100.0,
        selected_count=2,
        currencies=("EUR", "USD"),
        turnover_by_currency=(("EUR", 9000.0), ("USD", 6225.0)),
        total_uah_turnover=15225.0,
        largest_uah_equivalent=6225.0,
        purchase_count=1,
        sale_count=1,
    )

    assert summary.selected_count == 2
    assert summary == replace(summary)
    with pytest.raises(FrozenInstanceError):
        summary.selected_count = 3  # type: ignore[misc]
