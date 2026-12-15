"""Тести формування та запису текстового звіту."""

from datetime import date
from pathlib import Path

from analysis import analyze_records
from loader import ExchangeRecord
from reporting import format_report, write_report


def _records() -> list[ExchangeRecord]:
    return [
        {
            "currency": "USD",
            "amount": 150.0,
            "rate": 41.5,
            "date": date(2026, 12, 1),
            "kind": "PURCHASE",
        },
        {
            "currency": "EUR",
            "amount": 200.0,
            "rate": 45.0,
            "date": date(2026, 12, 2),
            "kind": "SALE",
        },
    ]


def test_format_report_contains_expected_metrics() -> None:
    """Перевіряє ключові показники та форматування звіту."""
    report = format_report(analyze_records(_records()))

    assert "Варіант: 23" in report
    assert "Кількість відібраних операцій: 2" in report
    assert "Унікальні валюти: EUR, USD" in report
    assert "EUR: 9000.00" in report
    assert "USD: 6225.00" in report
    assert "Загальний гривневий оборот: 15225.00 грн" in report
    assert "Найбільший гривневий еквівалент: 6225.00 грн" in report
    assert report.endswith("\n")


def test_empty_report_describes_absence_of_data() -> None:
    """Порожня вибірка має зрозуміле текстове представлення."""
    report = format_report(analyze_records([]))

    assert "Кількість відібраних операцій: 0" in report
    assert "Унікальні валюти: немає" in report
    assert "Оборот за валютою (грн):\n  Даних немає." in report
    assert "Найбільший гривневий еквівалент: немає даних." in report


def test_write_report_creates_parent_and_preserves_utf8(tmp_path: Path) -> None:
    """Файл записується в UTF-8, а відсутній каталог створюється."""
    output = tmp_path / "nested" / "reports" / "summary.txt"
    expected = "Звіт українською мовою\nСума: 123.45\n"

    write_report(output, expected)

    assert output.read_text(encoding="utf-8") == expected
