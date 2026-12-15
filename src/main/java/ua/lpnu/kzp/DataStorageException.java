package ua.lpnu.kzp;

/** Повідомляє про помилку зберігання, читання або перетворення даних. */
public final class DataStorageException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Створює виняток із повідомленням.
     *
     * @param message опис помилки
     */
    public DataStorageException(String message) {
        super(message);
    }

    /**
     * Створює виняток із повідомленням і першопричиною.
     *
     * @param message опис операції, яка завершилася помилкою
     * @param cause початкова технічна причина
     */
    public DataStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}