package configlang;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Проверяет значения, композицию конструкций и ошибки языка. */
class ConfigTranslatorTest {
    private final ConfigTranslator translator = new ConfigTranslator();

    @ParameterizedTest
    @CsvSource({"0.,0", "007.050,7.050", "123456789012345678901.123456789,123456789012345678901.123456789"})
    void translatesNumbersWithoutLosingPrecision(String source, String expected) {
        JsonNode number = translator.evaluate(source);

        assertTrue(number.isNumber());
        assertEquals(new BigDecimal(expected), number.decimalValue());
    }

    @Test
    void translatesUnicodeAndEmptyStrings() {
        assertEquals("Это строка ☀", translator.evaluate("@\"Это строка ☀\"").textValue());
        assertEquals("", translator.evaluate("@\"\"").textValue());
    }

    @Test
    void keepsPunctuationAndBackslashesInsideStrings() {
        String text = "$[A: |B|], C:\\data";
        assertEquals(text, translator.evaluate("@\"" + text + "\"").textValue());
    }

    @Test
    void translatesEmptyAndDeeplyNestedDictionaries() {
        assertTrue(translator.evaluate("$[]").isObject());
        assertTrue(translator.evaluate("$[]").isEmpty());
        JsonNode result = translator.evaluate("$[A: $[B: $[EMPTY: $[], NUMBER: 3.25]], TEXT: @\"значение\"]");

        assertEquals(new BigDecimal("3.25"), result.at("/A/B/NUMBER").decimalValue());
        assertTrue(result.at("/A/B/EMPTY").isObject());
        assertEquals("значение", result.at("/TEXT").textValue());
    }

    @Test
    void resolvesAllConstantTypesAndReferencesInsideDeclarations() {
        JsonNode value = translator.evaluate("""
                PORT: 8080.
                TEXT: @"локальный"
                SERVICE: $[PORT: |PORT|, LABEL: |TEXT|]
                DEFAULT: |SERVICE|
                $[PRIMARY: |DEFAULT|, FALLBACK: $[SERVICE: |SERVICE|]]
                """);

        assertEquals(new BigDecimal("8080"), value.at("/PRIMARY/PORT").decimalValue());
        assertEquals("локальный", value.at("/PRIMARY/LABEL").textValue());
        assertEquals(value.at("/PRIMARY"), value.at("/FALLBACK/SERVICE"));
        assertTrue(value.path("PORT").isMissingNode());
        assertTrue(value.path("DEFAULT").isMissingNode());
    }

    @Test
    void resolvesAReferenceAsTheRootValue() {
        assertEquals("пример", translator.evaluate("ROOT: @\"пример\"\n|ROOT|").textValue());
    }

    @Test
    void keepsDictionaryKeysIndependentOfConstantNames() {
        JsonNode value = translator.evaluate("A: 7.\n$[A: 9., B: |A|]");
        assertEquals(9, value.path("A").intValue());
        assertEquals(7, value.path("B").intValue());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", "A: 1.", "12", "-1.0", "+1.0", ".5", "1.2e3", "\"plain\"", "@\"unfinished",
            "@\"one\ntwo\"", "$[lower: 1.]", "$[A1: 1.]", "$[К: 1.]", "$[A_B: 1.]", "$[A 1.]",
            "$[A: 1. B: 2.]", "$[A: 1.,]", "$[A: 1.", "$[A: ]", "$[A: 1.]]", "$[] @\"extra\"",
            "$ [A: 1.]", "|A", "A: 1.\n$[]\nB: 2."
    })
    void rejectsInvalidSyntax(String source) {
        ConfigException error = assertThrows(ConfigException.class, () -> translator.evaluate(source));
        assertTrue(error.getMessage().contains("Синтаксическая ошибка"), error.getMessage());
    }

    @Test
    void reportsLineAndColumnForSyntaxErrors() {
        ConfigException error = assertThrows(ConfigException.class, () -> translator.evaluate("$[\n  A 1.\n]"));
        assertTrue(error.getMessage().contains("строка 2, столбец 5"), error.getMessage());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "|MISSING|;Константа MISSING не объявлена",
            "A: |B| B: 1. |A|;Константа B не объявлена",
            "A: |A| |A|;Константа A не объявлена",
            "A: 1. A: 2. |A|;Константа A уже объявлена",
            "$[A: 1., A: 2.];Повторяющийся ключ A"
    })
    void reportsSemanticErrors(String source, String expected) {
        ConfigException error = assertThrows(ConfigException.class, () -> translator.evaluate(source));
        assertTrue(error.getMessage().contains(expected), error.getMessage());
    }
}
