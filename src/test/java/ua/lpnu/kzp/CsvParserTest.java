package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

class CsvParserTest {

    @Test
    void parsesPlainCsvAndPreservesTrailingEmptyField() throws Exception {
        assertEquals(List.of(List.of("a", "b", "")),
                CsvParser.parseDocument("a,b,\r\n"));
    }

    @Test
    void parsesCommaEscapedQuoteAndMultilineField() throws Exception {
        String csv = "id,text\r\n1,\"слово, \"\"тест\"\"\nдругий рядок\"\r\n";

        assertEquals(List.of(
                List.of("id", "text"),
                List.of("1", "слово, \"тест\"\nдругий рядок")),
                CsvParser.parseDocument(csv));
    }

    @Test
    void acceptsLfAndCrLfRecordSeparators() throws Exception {
        assertEquals(List.of(List.of("a", "b"), List.of("c", "d")),
                CsvParser.parseDocument("a,b\nc,d\n"));
        assertEquals(List.of(List.of("a", "b"), List.of("c", "d")),
                CsvParser.parseDocument("a,b\r\nc,d\r\n"));
    }

    @Test
    void emptyDocumentProducesNoRecords() throws Exception {
        assertEquals(List.of(), CsvParser.parseDocument(""));
    }

    @Test
    void rejectsUnclosedQuoteAndCharactersAfterClosingQuote() {
        assertThrows(DataStorageException.class,
                () -> CsvParser.parseDocument("a,\"not closed"));
        assertThrows(DataStorageException.class,
                () -> CsvParser.parseDocument("\"value\"x,next"));
        assertThrows(DataStorageException.class,
                () -> CsvParser.parseDocument("unquoted\"quote"));
    }
}