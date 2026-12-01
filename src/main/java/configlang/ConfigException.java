package configlang;

import org.antlr.v4.runtime.Token;

/** Ошибка входного файла с позицией в исходном тексте. */
final class ConfigException extends RuntimeException {
    ConfigException(String category, int line, int column, String message) {
        super("%s (строка %d, столбец %d): %s".formatted(category, line, column, message));
    }

    static ConfigException semantic(Token token, String message) {
        return new ConfigException("Ошибка константы или словаря",
                token.getLine(), token.getCharPositionInLine() + 1, message);
    }
}
