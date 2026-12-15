package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/** Типобезпечне параметризоване сховище об'єктів у пам'яті. *
 *
 * @param <T> тип об'єктів, які зберігаються в репозиторії
 */
public final class Repository<T> {

    private final List<T> items = new ArrayList<>();

    /** Створює порожнє сховище. */
    public Repository() {
    }

    /**
     * Додає непорожній запис до сховища.
     *
     * @param item запис потрібного типу
     * @throws NullPointerException якщо item дорівнює null
     */
    public void add(T item) {
        items.add(Objects.requireNonNull(item, "Запис сховища не може бути null"));
    }

    /**
     * Повертає незмінний знімок усіх записів у порядку додавання.
     *
     * @return незмінна копія вмісту сховища
     */
    public List<T> all() {
        return List.copyOf(items);
    }

    /**
     * Повертає незмінний список записів, що задовольняють умову.
     *
     * @param condition умова відбору
     * @return записи, для яких condition повертає true
     * @throws NullPointerException якщо condition дорівнює null
     */
    public List<T> find(Predicate<? super T> condition) {
        Objects.requireNonNull(condition, "Умова пошуку не може бути null");
        return items.stream().filter(condition).toList();
    }
}