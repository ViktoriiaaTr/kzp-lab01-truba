"""Формування та запис сумісного текстового звіту."""

from pathlib import Path

from models import AnalysisResult

KIND_LABELS = {"PURCHASE": "купівля", "SALE": "продаж"}


def format_report(result: AnalysisResult) -> str:
    """Форматує результат у попередньому форматі ЛР6 із назвою ЛР7."""
    summary = result.summary
    turnover = dict(summary.turnover_by_currency)
    largest_record = result.largest_record
    largest_value = summary.largest_uah_equivalent

    lines = [
        "Лабораторна робота №7 — Об'єктно-орієнтована обробка даних у Python",
        "Варіант: 23",
        "Предметна область: Обмінний пункт",
        f"Умова відбору: amount > {summary.threshold:.2f}",
        f"Кількість відібраних операцій: {summary.selected_count}",
        "Унікальні валюти: "
        + (", ".join(summary.currencies) if summary.currencies else "немає"),
        "Оборот за валютою (грн):",
    ]

    if turnover:
        lines.extend(
            f"  {currency}: {turnover[currency]:.2f}" for currency in summary.currencies
        )
    else:
        lines.append("  Даних немає.")

    lines.append(f"Загальний гривневий оборот: {summary.total_uah_turnover:.2f} грн")

    if largest_record is None or largest_value is None:
        lines.append("Найбільший гривневий еквівалент: немає даних.")
    else:
        kind_label = KIND_LABELS[largest_record.kind]
        lines.append(f"Найбільший гривневий еквівалент: {largest_value:.2f} грн")
        lines.append(
            "  Операція: "
            f"{largest_record.currency}, "
            f"{largest_record.amount:.2f} × {largest_record.rate:.2f}, "
            f"{kind_label}, {largest_record.operation_date.isoformat()}"
        )
        lines.append(
            f"  Перевірка: uah_equivalent = {largest_record.uah_value():.2f} грн"
        )

    lines.append("Додаткові показники:")
    lines.append(f"  Кількість купівель: {summary.purchase_count}")
    lines.append(f"  Кількість продажів: {summary.sale_count}")
    return "\n".join(lines) + "\n"


def write_report(path: Path, text: str) -> None:
    """Записує звіт через Path/with у кодуванні UTF-8."""
    output_path = Path(path)
    output_path.parent.mkdir(parents=True, exist_ok=True)
    with output_path.open("w", encoding="utf-8", newline="\n") as target:
        target.write(text)
