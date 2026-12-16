"""Об'єктна модель валютних операцій обмінного пункту"""

from __future__ import annotations

import math
from abc import ABC, abstractmethod
from dataclasses import dataclass
from datetime import date
from typing import ClassVar, Protocol, runtime_checkable


@runtime_checkable
class HasUahValue(Protocol):
    """Контракт об'єкта, який уміє обчислювати гривневий еквівалент."""

    def uah_value(self) -> float:
        """Повертає знаковий гривневий еквівалент операції."""
        ...


class ExchangeOperation(ABC):
    """Базова валютна операція зі спільним перевіреним станом.

    Атрибути amount і rate доступні як властивості. Setter-и дозволяють
    змінювати їх, але завжди зберігають інваріант: число скінченне й не від'ємне.
    """

    KIND: ClassVar[str] = "UNKNOWN"

    def __init__(
        self,
        currency: str,
        amount: float,
        rate: float,
        operation_date: date,
    ) -> None:
        """Створює операцію та перевіряє всі спільні поля."""
        self.currency = currency
        self.amount = amount
        self.rate = rate
        if not isinstance(operation_date, date):
            raise ValueError("Дата операції має бути об'єктом datetime.date")
        self._date = operation_date

    @property
    def currency(self) -> str:
        """Повертає нормалізований код валюти."""
        return self._currency

    @currency.setter
    def currency(self, value: str) -> None:
        """Встановлює непорожній код валюти."""
        if not isinstance(value, str) or not value.strip():
            raise ValueError("Валюта не може бути порожньою")
        self._currency = value.strip()

    @property
    def amount(self) -> float:
        """Повертає суму операції в іноземній валюті."""
        return self._amount

    @amount.setter
    def amount(self, value: float) -> None:
        """Встановлює скінченну невід'ємну суму; нуль дозволений."""
        self._amount = self._validated_non_negative(value, "Сума")

    @property
    def rate(self) -> float:
        """Повертає курс обміну."""
        return self._rate

    @rate.setter
    def rate(self, value: float) -> None:
        """Встановлює скінченний невід'ємний курс; нуль дозволений."""
        self._rate = self._validated_non_negative(value, "Курс")

    @property
    def operation_date(self) -> date:
        """Повертає незмінну дату операції."""
        return self._date

    @property
    def kind(self) -> str:
        """Повертає напрям операції, визначений підкласом."""
        return self.KIND

    @staticmethod
    def _validated_non_negative(value: float, field_name: str) -> float:
        """Перевіряє числове значення та повертає його як float."""
        if isinstance(value, bool) or not isinstance(value, int | float):
            raise ValueError(f"{field_name} має бути числом")
        number = float(value)
        if not math.isfinite(number) or number < 0:
            raise ValueError(f"{field_name} має бути скінченним і не від'ємним")
        return number

    @abstractmethod
    def uah_value(self) -> float:
        """Оголошує поліморфну операцію для підкласів."""
        raise NotImplementedError

    def _state(self) -> tuple[str, float, float, date]:
        """Повертає поля, які визначають рівність двох операцій."""
        return (self.currency, self.amount, self.rate, self.operation_date)

    def __str__(self) -> str:
        """Повертає коротке зрозуміле подання операції."""
        return (
            f"{self.kind}: {self.currency}, {self.amount:.2f} × {self.rate:.2f} "
            f"= {self.uah_value():.2f} грн ({self.operation_date.isoformat()})"
        )

    def __repr__(self) -> str:
        """Повертає діагностичне подання з назвою конкретного підкласу."""
        return (
            f"{type(self).__name__}(currency={self.currency!r}, "
            f"amount={self.amount!r}, rate={self.rate!r}, "
            f"operation_date={self.operation_date!r})"
        )

    def __eq__(self, other: object) -> bool:
        """Порівнює операції одного підкласу за всіма спільними полями."""
        if not isinstance(other, ExchangeOperation):
            return NotImplemented
        return type(self) is type(other) and self._state() == other._state()


class PurchaseOperation(ExchangeOperation):
    """Операція купівлі валюти обмінним пунктом."""

    KIND = "PURCHASE"

    def __init__(
        self, currency: str, amount: float, rate: float, operation_date: date
    ) -> None:
        """Створює купівлю та делегує спільну перевірку базовому класу."""
        super().__init__(currency, amount, rate, operation_date)

    def uah_value(self) -> float:
        """Повертає додатний гривневий еквівалент купівлі."""
        return self.amount * self.rate


class SaleOperation(ExchangeOperation):
    """Операція продажу валюти обмінним пунктом."""

    KIND = "SALE"

    def __init__(
        self, currency: str, amount: float, rate: float, operation_date: date
    ) -> None:
        """Створює продаж та делегує спільну перевірку базовому класу."""
        super().__init__(currency, amount, rate, operation_date)

    def uah_value(self) -> float:
        """Повертає від'ємний гривневий еквівалент продажу."""
        return -(self.amount * self.rate)


@dataclass(frozen=True)
class ExchangeSummary:
    """Незмінне значення з підсумковими показниками валютного обороту."""

    threshold: float
    selected_count: int
    currencies: tuple[str, ...]
    turnover_by_currency: tuple[tuple[str, float], ...]
    total_uah_turnover: float
    largest_uah_equivalent: float | None
    purchase_count: int
    sale_count: int


@dataclass(frozen=True)
class AnalysisResult:
    """Результат аналізу: відібрані об'єкти та незмінний підсумок."""

    selected_records: tuple[ExchangeOperation, ...]
    largest_record: ExchangeOperation | None
    summary: ExchangeSummary
