"""Завантаження CSV та перетворення рядків на типізовані записи."""

from __future__ import annotations

import csv
import math
from datetime import date
from pathlib import Path
from typing import TypedDict

from errors import DataError

REQUIRED_FIELDS = ("currency", "amount", "rate", "date", "kind")
VALID_KINDS = frozenset({"PURCHASE", "SALE"})
EXTRA_FIELDS_KEY = "__extra_fields__"


class ExchangeRecord(TypedDict):
    """Типізований запис валютної операції."""

    currency: str
    amount: float
    rate: float
    date: date
    kind: str


def _parse_number(value: str | None, field_name: str, row_number: int) -> float:
    """Перетворює поле на скінченне невід'ємне число."""
    if not isinstance(value, str):
        raise DataError(f"Рядок {row_number}: поле {field_name} має містити число")
    try:
        number = float(value)
    except ValueError as error:
        raise DataError(
            f"Рядок {row_number}: поле {field_name} має містити число"
        ) from error

    if not math.isfinite(number):
        raise DataError(
            f"Рядок {row_number}: поле {field_name} має бути скінченним числом"
        )
    if number < 0:
        raise DataError(f"Рядок {row_number}: поле {field_name} не може бути від'ємним")
    return number


def _parse_record(
    row: dict[str, str | list[str] | None], row_number: int
) -> ExchangeRecord:
    """Перетворює один рядок DictReader на ExchangeRecord."""
    if EXTRA_FIELDS_KEY in row:
        raise DataError(
            f"Рядок {row_number}: знайдено більше значень, ніж стовпців у заголовку"
        )

    currency_value = row.get("currency")
    if not isinstance(currency_value, str) or not currency_value.strip():
        raise DataError(f"Рядок {row_number}: поле currency не може бути порожнім")

    amount = _parse_number(row.get("amount"), "amount", row_number)
    rate = _parse_number(row.get("rate"), "rate", row_number)

    date_value = row.get("date")
    if not isinstance(date_value, str) or not date_value.strip():
        raise DataError(f"Рядок {row_number}: поле date не може бути порожнім")
    try:
        operation_date = date.fromisoformat(date_value.strip())
    except ValueError as error:
        raise DataError(
            f"Рядок {row_number}: поле date має бути у форматі YYYY-MM-DD"
        ) from error

    kind_value = row.get("kind")
    if not isinstance(kind_value, str) or not kind_value.strip():
        raise DataError(f"Рядок {row_number}: поле kind не може бути порожнім")
    kind = kind_value.strip().upper()
    if kind not in VALID_KINDS:
        allowed = ", ".join(sorted(VALID_KINDS))
        raise DataError(
            f"Рядок {row_number}: поле kind має бути одним із значень: {allowed}"
        )

    return {
        "currency": currency_value.strip(),
        "amount": amount,
        "rate": rate,
        "date": operation_date,
        "kind": kind,
    }


def load_records(path: Path) -> list[ExchangeRecord]:
    """Читає CSV у UTF-8 та повертає список перевірених записів.

    Порожній файл без заголовка є помилкою. Файл із правильним заголовком,
    але без рядків даних, повертає порожній список.
    """
    source_path = Path(path)

    try:
        with source_path.open("r", encoding="utf-8", newline="") as source:
            reader = csv.DictReader(source, restkey=EXTRA_FIELDS_KEY)
            fieldnames = reader.fieldnames

            if fieldnames is None:
                raise DataError("CSV-файл порожній або не містить заголовка")
            if len(fieldnames) != len(set(fieldnames)):
                raise DataError("CSV-заголовок містить повторювані назви стовпців")

            missing_fields = sorted(set(REQUIRED_FIELDS) - set(fieldnames))
            unexpected_fields = sorted(set(fieldnames) - set(REQUIRED_FIELDS))
            if missing_fields or unexpected_fields:
                details: list[str] = []
                if missing_fields:
                    details.append(f"відсутні: {', '.join(missing_fields)}")
                if unexpected_fields:
                    details.append(f"невідомі: {', '.join(unexpected_fields)}")
                message = "Некоректний CSV-заголовок (" + "; ".join(details) + ")"
                raise DataError(message)

            records: list[ExchangeRecord] = []
            for row_number, row in enumerate(reader, start=2):
                records.append(_parse_record(row, row_number))

            return records
    except UnicodeDecodeError as error:
        message = f"Файл {source_path} не має коректного кодування UTF-8"
        raise DataError(message) from error
    except csv.Error as error:
        message = f"Не вдалося розібрати CSV-файл {source_path}: {error}"
        raise DataError(message) from error
