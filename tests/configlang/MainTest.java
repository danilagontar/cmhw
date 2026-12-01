package configlang;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Проверяет контракт CLI, кодировку, файлы и диагностические сообщения. */
class MainTest {
    private static final ObjectMapper JSON = new ObjectMapper();
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();

    @TempDir
    Path directory;

    private Path input;
    private Path output;

    @BeforeEach
    void preparePaths() {
        input = directory.resolve("входной файл.conf");
        output = directory.resolve("выходной файл.json");
    }

    @Test
    void writesValidJsonAndSupportsOptionsInEitherOrder() throws IOException {
        Files.writeString(input, "ROOT: @\"Искра\\дом\"\n$[MESSAGE: |ROOT|, COUNT: 2.]");

        assertEquals(0, run("--output", output.toString(), "--input", input.toString()));
        JsonNode result = JSON.readTree(Files.readString(output));
        assertEquals("Искра\\дом", result.path("MESSAGE").textValue());
        assertEquals(2, result.path("COUNT").intValue());
        assertEquals("", errors());
    }

    @Test
    void printsHelpWithoutAccessingFiles() {
        assertEquals(0, run("--help"));
        assertTrue(out.toString(StandardCharsets.UTF_8).contains("--input"));
        assertFalse(Files.exists(output));
    }

    @Test
    void rejectsMissingDuplicateAndUnknownOptions() {
        assertEquals(2, run());
        assertEquals(2, run("--input"));
        assertEquals(2, run("--input", "--output"));
        assertEquals(2, run("--input", "first", "--input", "second"));
        assertEquals(2, run("--unknown", "value"));
        assertTrue(errors().contains("Ошибка аргументов"));
        assertFalse(Files.exists(output));
    }

    @Test
    void leavesExistingOutputIntactIfInputIsInvalid() throws IOException {
        Files.writeString(input, "$[NAME: ]");
        Files.writeString(output, "previous output");

        assertEquals(3, translate(input, output));
        assertEquals("previous output", Files.readString(output));
        assertTrue(errors().contains("строка 1, столбец 9"), errors());
    }

    @Test
    void doesNotCreateOutputForAnUndefinedConstant() throws IOException {
        Files.writeString(input, "|UNDEFINED|");

        assertEquals(3, translate(input, output));
        assertFalse(Files.exists(output));
        assertTrue(errors().contains("Константа UNDEFINED не объявлена"));
    }

    @Test
    void reportsFileReadAndWriteErrors() throws IOException {
        assertEquals(4, translate(input, output));
        assertFalse(Files.exists(output));
        Files.writeString(input, "$[]");
        assertEquals(4, translate(input, directory.resolve("missing/result.json")));
        assertTrue(errors().contains("Ошибка файла"));
    }

    @ParameterizedTest
    @CsvSource({
            "web-server, /SERVER/NETWORK/PORT, 8080",
            "greenhouse, /GREENHOUSE/ZONE/SENSOR/TARGET, 23.50",
            "library, /LIBRARY/SERVICES/LOANS/MAXDAYS, 21"
    })
    void convertsEachExample(String name, String pointer, String expected) throws IOException {
        assertEquals(0, translate(Path.of("examples", name + ".conf"), output), errors());
        JsonNode result = JSON.readTree(Files.readString(output));
        assertEquals(Double.parseDouble(expected), result.at(pointer).doubleValue());
    }

    private int translate(Path from, Path to) {
        return run("--input", from.toString(), "--output", to.toString());
    }

    private int run(String... args) {
        return Main.run(args, new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
    }

    private String errors() {
        return err.toString(StandardCharsets.UTF_8);
    }
}
