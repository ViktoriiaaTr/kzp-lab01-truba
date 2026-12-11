"""Тести командного інтерфейсу."""

from pathlib import Path

from cli import main


def test_cli_success_writes_report(tmp_path: Path, capsys) -> None:
    """Успішний CLI повертає код 0 і створює файл звіту."""
    source = tmp_path / "input.csv"
    output = tmp_path / "nested" / "summary.txt"
    source.write_text(
        "currency,amount,rate,date,kind\nUSD,150,41.5,2026-12-01,PURCHASE\n",
        encoding="utf-8",
    )

    exit_code = main([str(source), str(output)])
    captured = capsys.readouterr()

    assert exit_code == 0
    assert "Варіант: 23" in captured.out
    assert "Звіт збережено" in captured.out
    assert captured.err == ""
    assert output.is_file()
    assert "Загальний гривневий оборот: 6225.00 грн" in output.read_text(
        encoding="utf-8"
    )


def test_cli_invalid_csv_returns_non_zero_and_stderr(tmp_path: Path, capsys) -> None:
    """Некоректний CSV повертає ненульовий код та повідомлення в stderr."""
    source = tmp_path / "broken.csv"
    output = tmp_path / "summary.txt"
    source.write_text(
        "currency,amount,rate,date,kind\nUSD,not-a-number,41.5,2026-12-01,PURCHASE\n",
        encoding="utf-8",
    )

    exit_code = main([str(source), str(output)])
    captured = capsys.readouterr()

    assert exit_code == 2
    assert "Помилка:" in captured.err
    assert "Рядок 2" in captured.err
    assert not output.exists()


def test_cli_missing_input_returns_non_zero(tmp_path: Path, capsys) -> None:
    """Відсутній вхідний файл обробляється без повідомлення про успіх."""
    output = tmp_path / "summary.txt"

    exit_code = main([str(tmp_path / "missing.csv"), str(output)])
    captured = capsys.readouterr()

    assert exit_code == 2
    assert "Помилка:" in captured.err
    assert "Звіт збережено" not in captured.out
