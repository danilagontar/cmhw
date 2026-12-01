package configlang;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Консольная точка входа для конвертации конфигурационного файла. */
public final class Main {
    private static final String INPUT = "--input";
    private static final String OUTPUT = "--output";
    private static final String USAGE = "Запуск: ./run.sh --input <входной файл> --output <выходной JSON>";
    private static final int SUCCESS = 0;
    private static final int ARGUMENT_ERROR = 2;
    private static final int CONFIG_ERROR = 3;
    private static final int FILE_ERROR = 4;
    private static final int HELP_ARGUMENT_COUNT = 1;

    private Main() {
    }

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length == HELP_ARGUMENT_COUNT && "--help".equals(args[0])) {
            out.println(USAGE);
            return SUCCESS;
        }

        try {
            Map<String, Path> paths = parsePaths(args);
            new ConfigTranslator().translate(paths.get(INPUT), paths.get(OUTPUT));
            return SUCCESS;
        } catch (IllegalArgumentException error) {
            err.println("Ошибка аргументов: " + error.getMessage());
            err.println(USAGE);
            return ARGUMENT_ERROR;
        } catch (ConfigException error) {
            err.println(error.getMessage());
            return CONFIG_ERROR;
        } catch (IOException error) {
            err.println("Ошибка файла: " + error.getMessage());
            return FILE_ERROR;
        }
    }

    private static Map<String, Path> parsePaths(String[] args) {
        Map<String, Path> paths = new HashMap<>();
        for (int index = 0; index < args.length; index += 2) {
            String option = args[index];
            if (!INPUT.equals(option) && !OUTPUT.equals(option)) {
                throw new IllegalArgumentException("неизвестный параметр " + option);
            }
            if (paths.containsKey(option)) {
                throw new IllegalArgumentException("повтор параметра " + option);
            }
            int valueIndex = index + 1;
            if (valueIndex == args.length || args[valueIndex].isBlank() || args[valueIndex].startsWith("--")) {
                throw new IllegalArgumentException("не задан путь для " + option);
            }
            paths.put(option, Path.of(args[valueIndex]));
        }
        if (!paths.containsKey(INPUT) || !paths.containsKey(OUTPUT)) {
            throw new IllegalArgumentException("укажи оба параметра: " + INPUT + " и " + OUTPUT);
        }
        return paths;
    }
}
