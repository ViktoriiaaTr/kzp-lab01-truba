"""Тести формування та запису текстового звіту."""

from datetime import date
from pathlib import Path

from analysis import analyze_records
from models import PurchaseOperation, SaleOperation
from reporting import format_report, write_report


def _operations() -> list[PurchaseOperation | SaleOperation]:
    return [
        PurchaseOperation("USD", 150, 41.5, date(2026, 12, 1)),
        SaleOperation("EUR", 200, 45, date(2026, 12, 2)),
    ]


def test_format_report_contains_variant_and_metrics() -> None:
    """Звіт містить обов'язкові поля в очікуваному форматі."""
    report = format_report(analyze_records(_operations()))

    assert "Лабораторна робота №7" in report
    assert "Варіант: 23" in report
    assert "Кількість відібраних операцій: 2" in report
    assert "Унікальні валюти: EUR, USD" in report
    assert "EUR: 9000.00" in report
    assert "USD: 6225.00" in report
    assert "Загальний гривневий оборот: 15225.00 грн" in report
    assert "Кількість купівель: 1" in report
    assert "Кількість продажів: 1" in report


def test_empty_report_has_explicit_empty_messages() -> None:
    """Звіт для порожнього входу явно повідомляє про відсутність даних."""
    report = format_report(analyze_records([]))

    assert "Кількість відібраних операцій: 0" in report
    assert "Унікальні валюти: немає" in report
    assert "Даних немає." in report
    assert "Найбільший гривневий еквівалент: немає даних." in report


def test_write_report_creates_parent_directory_and_uses_utf8(tmp_path: Path) -> None:
    """Запис звіту створює каталог і зберігає UTF-8 текст."""
    target = tmp_path / "nested" / "reports" / "summary.txt"
    expected = format_report(analyze_records(_operations()))

    write_report(target, expected)

    assert target.read_text(encoding="utf-8") == expected
