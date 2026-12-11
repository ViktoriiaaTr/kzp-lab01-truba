"""Формування та запис детермінованого текстового звіту."""

from pathlib import Path

from analysis import AnalysisResult, uah_equivalent

KIND_LABELS = {"PURCHASE": "купівля", "SALE": "продаж"}


def format_report(result: AnalysisResult) -> str:
    """Форматує результат аналізу українською мовою."""
    selected_records = result["selected_records"]
    currencies = sorted(result["currencies"])
    turnover = result["turnover_by_currency"]
    largest_record = result["largest_record"]
    largest_value = result["largest_uah_equivalent"]

    lines = [
        "Лабораторна робота №6 — Обробка даних засобами Python",
        "Варіант: 23",
        "Предметна область: Обмінний пункт",
        f"Умова відбору: amount > {result['threshold']:.2f}",
        f"Кількість відібраних операцій: {len(selected_records)}",
        "Унікальні валюти: " + (", ".join(currencies) if currencies else "немає"),
        "Оборот за валютою (грн):",
    ]

    if turnover:
        lines.extend(
            f"  {currency}: {turnover[currency]:.2f}" for currency in sorted(turnover)
        )
    else:
        lines.append("  Даних немає.")

    lines.append(f"Загальний гривневий оборот: {result['total_uah_turnover']:.2f} грн")

    if largest_record is None or largest_value is None:
        lines.append("Найбільший гривневий еквівалент: немає даних.")
    else:
        kind_label = KIND_LABELS[largest_record["kind"]]
        lines.append(f"Найбільший гривневий еквівалент: {largest_value:.2f} грн")
        lines.append(
            "  Операція: "
            f"{largest_record['currency']}, "
            f"{largest_record['amount']:.2f} × {largest_record['rate']:.2f}, "
            f"{kind_label}, {largest_record['date'].isoformat()}"
        )
        lines.append(
            f"  Перевірка: uah_equivalent = {uah_equivalent(largest_record):.2f} грн"
        )

    lines.append("Додаткові показники:")
    for label, value in result["extra_metrics"].items():
        lines.append(f"  {label}: {value}")

    return "\n".join(lines) + "\n"


def write_report(path: Path, text: str) -> None:
    """Записує звіт у UTF-8; створює батьківський каталог за потреби."""
    output_path = Path(path)
    output_path.parent.mkdir(parents=True, exist_ok=True)
    with output_path.open("w", encoding="utf-8", newline="\n") as target:
        target.write(text)
