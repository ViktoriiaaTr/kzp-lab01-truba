"""Тести успішного та помилкового сценаріїв CLI."""

from pathlib import Path

from cli import main


def test_cli_writes_report_and_returns_zero(tmp_path: Path, capsys) -> None:
    """Успішний CLI записує файл, друкує звіт і повертає 0."""
    project_root = Path(__file__).parents[1]
    input_csv = project_root / "data" / "input.csv"
    output_report = tmp_path / "reports" / "result.txt"

    exit_code = main([str(input_csv), str(output_report)])
    captured = capsys.readouterr()

    assert exit_code == 0
    assert output_report.exists()
    assert "Варіант: 23" in output_report.read_text(encoding="utf-8")
    assert "Звіт збережено:" in captured.out
    assert captured.err == ""


def test_cli_returns_non_zero_for_invalid_csv(tmp_path: Path, capsys) -> None:
    """Некоректний CSV повертає ненульовий код і зрозуміле повідомлення."""
    invalid_csv = tmp_path / "invalid.csv"
    invalid_csv.write_text(
        "currency,amount,rate,date,kind\nUSD,not-a-number,41,2026-12-01,PURCHASE\n",
        encoding="utf-8",
    )
    output_report = tmp_path / "result.txt"

    exit_code = main([str(invalid_csv), str(output_report)])
    captured = capsys.readouterr()

    assert exit_code == 2
    assert "Помилка:" in captured.err
    assert "Рядок 2" in captured.err
    assert not output_report.exists()


def test_cli_returns_non_zero_for_missing_file(tmp_path: Path, capsys) -> None:
    """Відсутній вхідний файл повертає код завершення 2."""
    exit_code = main([str(tmp_path / "missing.csv"), str(tmp_path / "out.txt")])
    captured = capsys.readouterr()

    assert exit_code == 2
    assert "Помилка:" in captured.err
