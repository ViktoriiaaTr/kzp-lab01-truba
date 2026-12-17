"""Тести CSV-завантажувача та фабрики об'єктів."""

from datetime import date
from pathlib import Path

import pytest

from errors import DataError
from loader import build_operation, load_records
from models import PurchaseOperation, SaleOperation


def _write_csv(tmp_path: Path, content: str) -> Path:
    path = tmp_path / "input.csv"
    path.write_text(content, encoding="utf-8")
    return path


def test_load_records_builds_both_subtypes_and_converts_types(tmp_path: Path) -> None:
    """Loader створює PurchaseOperation та SaleOperation із CSV."""
    path = _write_csv(
        tmp_path,
        "currency,amount,rate,date,kind\n"
        "USD,125.5,41.2,2026-12-01,purchase\n"
        "EUR,75,45,2026-12-02,sale\n",
    )

    operations = load_records(path)

    assert len(operations) == 2
    assert isinstance(operations[0], PurchaseOperation)
    assert isinstance(operations[1], SaleOperation)
    assert operations[0].amount == 125.5
    assert operations[0].operation_date == date(2026, 12, 1)
    assert operations[1].uah_value() == -3375.0


def test_loader_keeps_quoted_comma_in_currency(tmp_path: Path) -> None:
    """Поле валюти з комою коректно читається за правилами CSV."""
    path = _write_csv(
        tmp_path,
        'currency,amount,rate,date,kind\n"USD, cash",125,41,2026-12-01,PURCHASE\n',
    )

    operation = load_records(path)[0]

    assert operation.currency == "USD, cash"


def test_header_only_csv_returns_empty_list(tmp_path: Path) -> None:
    """CSV із правильним заголовком і без даних є порожнім набором."""
    path = _write_csv(tmp_path, "currency,amount,rate,date,kind\n")

    assert load_records(path) == []


def test_completely_empty_csv_raises_data_error(tmp_path: Path) -> None:
    """Файл без заголовка відхиляється з контрольованою помилкою."""
    path = _write_csv(tmp_path, "")

    with pytest.raises(DataError, match="не містить заголовка"):
        load_records(path)


def test_missing_column_raises_data_error(tmp_path: Path) -> None:
    """Відсутнє обов'язкове поле визначається під час перевірки заголовка."""
    path = _write_csv(tmp_path, "currency,amount,rate,date\nUSD,120,41,2026-12-01\n")

    with pytest.raises(DataError, match="kind"):
        load_records(path)


@pytest.mark.parametrize(
    ("field", "value", "message"),
    [
        ("amount", "abc", "поле amount має містити число"),
        ("rate", "NaN", "поле rate має бути скінченним"),
        ("amount", "inf", "поле amount має бути скінченним"),
        ("amount", "-1", "поле amount не може бути від'ємним"),
        ("rate", "-2", "поле rate не може бути від'ємним"),
        ("date", "2026-13-40", "поле date має бути у форматі"),
        ("kind", "REFUND", "поле kind має бути одним із значень"),
        ("currency", "", "поле currency не може бути порожнім"),
    ],
)
def test_invalid_row_reports_line_number(
    tmp_path: Path, field: str, value: str, message: str
) -> None:
    """Помилковий рядок містить номер фізичного рядка CSV та назву поля."""
    values = {
        "currency": "USD",
        "amount": "120",
        "rate": "41.5",
        "date": "2026-12-01",
        "kind": "PURCHASE",
    }
    values[field] = value
    field_order = ("currency", "amount", "rate", "date", "kind")
    row = ",".join(values[name] for name in field_order)
    path = _write_csv(
        tmp_path,
        "currency,amount,rate,date,kind\n" + row + "\n",
    )

    with pytest.raises(DataError, match="Рядок 2") as error:
        load_records(path)

    assert message in str(error.value)


def test_zero_amount_and_rate_are_allowed(tmp_path: Path) -> None:
    """Нульові сума й курс допустимі та можуть бути створені з CSV."""
    path = _write_csv(
        tmp_path,
        "currency,amount,rate,date,kind\nUSD,0,0,2026-12-01,PURCHASE\n",
    )

    operation = load_records(path)[0]

    assert operation.amount == 0.0
    assert operation.rate == 0.0


def test_short_row_raises_data_error(tmp_path: Path) -> None:
    """Пропущене значення поля не ігнорується."""
    path = _write_csv(
        tmp_path,
        "currency,amount,rate,date,kind\nUSD,120,41,2026-12-01\n",
    )

    with pytest.raises(DataError, match="поле kind"):
        load_records(path)


def test_extra_csv_value_is_rejected(tmp_path: Path) -> None:
    """Зайве значення у рядку є помилкою, а не мовчки ігнорується."""
    path = _write_csv(
        tmp_path,
        "currency,amount,rate,date,kind\nUSD,120,41,2026-12-01,PURCHASE,extra\n",
    )

    with pytest.raises(DataError, match="більше значень"):
        load_records(path)


def test_build_operation_rejects_unknown_kind() -> None:
    """Фабрика відхиляє непідтримуваний напрям операції."""
    with pytest.raises(DataError, match="kind має бути"):
        build_operation(
            {
                "currency": "USD",
                "amount": "10",
                "rate": "40",
                "date": "2026-12-01",
                "kind": "REFUND",
            },
            row_number=7,
        )
