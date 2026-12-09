package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Field;
import java.util.Map;

import org.junit.jupiter.api.Test;

class CsvColumnTest {

    @Test
    void annotationIsRetainedAtRuntimeAndTargetsFields() {
        Retention retention = CsvColumn.class.getAnnotation(Retention.class);
        Target target = CsvColumn.class.getAnnotation(Target.class);

        assertNotNull(retention);
        assertEquals(RetentionPolicy.RUNTIME, retention.value());
        assertNotNull(target);
        assertEquals(java.util.Set.of(ElementType.FIELD), java.util.Set.of(target.value()));
    }

    @Test
    void allVariantFieldsExposeExpectedCsvNamesThroughReflection() throws Exception {
        Map<String, String> expected = Map.of(
                "currency", "валюта",
                "amount", "сума",
                "rate", "курс",
                "date", "дата",
                "kind", "вид");

        for (Map.Entry<String, String> entry : expected.entrySet()) {
            Field field = ExchangeOperation.class.getDeclaredField(entry.getKey());
            CsvColumn annotation = field.getAnnotation(CsvColumn.class);
            assertNotNull(annotation, entry.getKey());
            assertEquals(entry.getValue(), annotation.value());
        }
    }
}