"""Тести CSV-завантажувача."""

from datetime import date
from pathlib import Path

import pytest

from errors import DataError
from loader import load_records


def _write_csv(tmp_path: Path, content: str) -> Path:
    path = tmp_path / "input.csv"
    path.write_text(content, encoding="utf-8")
    return path


def test_load_records_converts_types_and_reads_quoted_comma(tmp_path: Path) -> None:
    """Перевіряє типи полів і CSV-поле, що містить кому."""
    path = _write_csv(
        tmp_path,
        'currency,amount,rate,date,kind\n"USD, cash",125.5,41.2,2026-12-01,purchase\n',
    )

    records = load_records(path)

    assert records == [
        {
            "currency": "USD, cash",
            "amount": 125.5,
            "rate": 41.2,
            "date": date(2026, 12, 1),
            "kind": "PURCHASE",
        }
    ]


def test_header_only_csv_returns_empty_list(tmp_path: Path) -> None:
    """Файл із заголовком, але без записів, є коректним порожнім набором."""
    path = _write_csv(tmp_path, "currency,amount,rate,date,kind\n")

    assert load_records(path) == []


def test_completely_empty_csv_raises_data_error(tmp_path: Path) -> None:
    """Порожній файл без заголовка відхиляється."""
    path = _write_csv(tmp_path, "")

    with pytest.raises(DataError, match="не містить заголовка"):
        load_records(path)


def test_missing_column_raises_data_error(tmp_path: Path) -> None:
    """Відсутній обов'язковий стовпець визначається до читання записів."""
    path = _write_csv(tmp_path, "currency,amount,rate,date\nUSD,120,41,2026-12-01\n")

    with pytest.raises(DataError, match="kind"):
        load_records(path)


def test_duplicate_header_raises_data_error(tmp_path: Path) -> None:
    """Повторювані назви стовпців є помилкою схеми."""
    path = _write_csv(
        tmp_path,
        "currency,amount,rate,date,kind,kind\nUSD,120,41,2026-12-01,SALE,SALE\n",
    )

    with pytest.raises(DataError, match="повторювані"):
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
def test_invalid_field_has_row_number(
    tmp_path: Path, field: str, value: str, message: str
) -> None:
    """Некоректне значення повідомляє номер рядка та поле."""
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
    """Нульові значення допустимі відповідно до правил Java-моделі ЛР5."""
    path = _write_csv(
        tmp_path,
        "currency,amount,rate,date,kind\nUSD,0,0,2026-12-01,PURCHASE\n",
    )

    record = load_records(path)[0]

    assert record["amount"] == 0.0
    assert record["rate"] == 0.0


def test_short_row_raises_data_error_with_field_name(tmp_path: Path) -> None:
    """Рядок із пропущеним значенням відхиляється."""
    path = _write_csv(
        tmp_path,
        "currency,amount,rate,date,kind\nUSD,120,41,2026-12-01\n",
    )

    with pytest.raises(DataError, match="поле kind"):
        load_records(path)


def test_row_with_extra_value_raises_data_error(tmp_path: Path) -> None:
    """Зайве значення в рядку не ігнорується."""
    path = _write_csv(
        tmp_path,
        "currency,amount,rate,date,kind\nUSD,120,41,2026-12-01,PURCHASE,unexpected\n",
    )

    with pytest.raises(DataError, match="більше значень"):
        load_records(path)


def test_conversion_error_keeps_original_cause(tmp_path: Path) -> None:
    """DataError зберігає початкову причину через raise ... from error."""
    path = _write_csv(
        tmp_path,
        "currency,amount,rate,date,kind\nUSD,not-a-number,41,2026-12-01,PURCHASE\n",
    )

    with pytest.raises(DataError) as error:
        load_records(path)

    assert isinstance(error.value.__cause__, ValueError)
