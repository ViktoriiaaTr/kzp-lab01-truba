package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;

class RepositoryTest {

    @Test
    void storesDifferentExchangeOperationSubtypes() {
        Repository<ExchangeOperation> repository = new Repository<>();
        repository.add(new PurchaseOperation("USD", 100.0, 41.5,
                LocalDate.parse("2026-11-01")));
        repository.add(new SaleOperation("EUR", 50.0, 45.0,
                LocalDate.parse("2026-11-02")));

        assertEquals(2, repository.all().size());
        assertEquals(PurchaseOperation.class, repository.all().get(0).getClass());
        assertEquals(SaleOperation.class, repository.all().get(1).getClass());
    }

    @Test
    void allReturnsAnImmutableSnapshot() {
        Repository<String> repository = new Repository<>();
        repository.add("one");
        List<String> snapshot = repository.all();
        repository.add("two");

        assertEquals(List.of("one"), snapshot);
        assertEquals(List.of("one", "two"), repository.all());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add("three"));
    }

    @Test
    void findAcceptsPredicateOfSupertypeAndReturnsImmutableResults() {
        Repository<String> repository = new Repository<>();
        repository.add("USD");
        repository.add("EUR");
        repository.add("UAH");
        Predicate<Object> startsWithU = value -> value.toString().startsWith("U");

        List<String> found = repository.find(startsWithU);

        assertEquals(List.of("USD", "UAH"), found);
        assertThrows(UnsupportedOperationException.class, () -> found.clear());
    }

    @Test
    void emptyRepositoryReturnsEmptyLists() {
        Repository<String> repository = new Repository<>();

        assertEquals(List.of(), repository.all());
        assertEquals(List.of(), repository.find(value -> true));
    }

    @Test
    void rejectsNullItemsAndPredicates() {
        Repository<String> repository = new Repository<>();

        assertThrows(NullPointerException.class, () -> repository.add(null));
        assertThrows(NullPointerException.class, () -> repository.find(null));
    }
}