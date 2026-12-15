package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.IOException;

import org.junit.jupiter.api.Test;

class DataStorageExceptionTest {

    @Test
    void storesMessage() {
        DataStorageException exception = new DataStorageException("Помилка CSV");

        assertEquals("Помилка CSV", exception.getMessage());
    }

    @Test
    void storesOriginalCause() {
        IOException cause = new IOException("disk unavailable");
        DataStorageException exception = new DataStorageException("Не вдалося записати файл", cause);

        assertEquals("Не вдалося записати файл", exception.getMessage());
        assertSame(cause, exception.getCause());
    }
}