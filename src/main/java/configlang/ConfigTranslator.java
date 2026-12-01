package configlang;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Преобразует учебную конфигурацию из UTF-8 в форматированный JSON. */
final class ConfigTranslator {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final BaseErrorListener DIAGNOSTICS = new SyntaxDiagnostics();

    void translate(Path input, Path output) throws IOException {
        String source = Files.readString(input, StandardCharsets.UTF_8);
        JsonNode value = evaluate(source);
        String json = JSON.writerWithDefaultPrettyPrinter().writeValueAsString(value);
        Files.writeString(output, json + "\n", StandardCharsets.UTF_8);
    }

    JsonNode evaluate(String source) {
        ConfigLexer lexer = new ConfigLexer(CharStreams.fromString(source));
        configureDiagnostics(lexer);
        ConfigParser parser = new ConfigParser(new CommonTokenStream(lexer));
        configureDiagnostics(parser);
        return new ConfigEvaluator().visit(parser.document());
    }

    private static void configureDiagnostics(Recognizer<?, ?> recognizer) {
        recognizer.removeErrorListeners();
        recognizer.addErrorListener(DIAGNOSTICS);
    }

    private static final class SyntaxDiagnostics extends BaseErrorListener {
        @Override
        public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol, int line,
                                int charPositionInLine, String message, RecognitionException cause) {
            throw new ConfigException("Синтаксическая ошибка", line, charPositionInLine + 1, message);
        }
    }
}
