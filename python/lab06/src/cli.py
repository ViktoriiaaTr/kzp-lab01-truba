"""Інтерфейс командного рядка для лабораторної роботи №6."""

from __future__ import annotations

import argparse
import sys
from pathlib import Path

from analysis import analyze_records
from errors import DataError
from loader import load_records
from reporting import format_report, write_report


def _configure_utf8_output() -> None:
    """За можливості налаштовує UTF-8 для консолі Windows."""
    for stream in (sys.stdout, sys.stderr):
        reconfigure = getattr(stream, "reconfigure", None)
        if callable(reconfigure):
            try:
                reconfigure(encoding="utf-8")
            except (OSError, ValueError):
                # Наприклад, тестова консоль може не дозволяти зміну кодування.
                pass


def build_parser() -> argparse.ArgumentParser:
    """Створює парсер аргументів CLI."""
    parser = argparse.ArgumentParser(
        prog="kzp-lab06",
        description="Аналіз валютних операцій обмінного пункту (варіант 23).",
    )
    parser.add_argument("input_csv", type=Path, help="шлях до вхідного CSV")
    parser.add_argument("output_report", type=Path, help="шлях до текстового звіту")
    return parser


def main(argv: list[str] | None = None) -> int:
    """Виконує завантаження, аналіз і запис звіту; повертає код завершення."""
    _configure_utf8_output()
    parser = build_parser()
    args = parser.parse_args(argv)

    try:
        records = load_records(args.input_csv)
        result = analyze_records(records)
        report_text = format_report(result)
        write_report(args.output_report, report_text)
    except (DataError, OSError) as error:
        print(f"Помилка: {error}", file=sys.stderr)
        return 2

    print(report_text, end="")
    print(f"Звіт збережено: {args.output_report}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
