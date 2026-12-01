package configlang;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.antlr.v4.runtime.Token;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/** Вычисляет объявления в порядке записи и строит дерево значений JSON. */
final class ConfigEvaluator extends ConfigBaseVisitor<JsonNode> {
    private static final JsonNodeFactory NODES = JsonNodeFactory.instance;
    private static final int STRING_PREFIX_LENGTH = 2;

    private final Map<String, JsonNode> constants = new HashMap<>();

    @Override
    public JsonNode visitDocument(ConfigParser.DocumentContext context) {
        for (ConfigParser.DeclarationContext declaration : context.declaration()) {
            Token name = declaration.NAME().getSymbol();
            if (constants.containsKey(name.getText())) {
                throw ConfigException.semantic(name, "Константа %s уже объявлена".formatted(name.getText()));
            }
            constants.put(name.getText(), visit(declaration.value()));
        }
        return visit(context.value());
    }

    @Override
    public JsonNode visitNumberValue(ConfigParser.NumberValueContext context) {
        return NODES.numberNode(new BigDecimal(context.NUMBER().getText()));
    }

    @Override
    public JsonNode visitStringValue(ConfigParser.StringValueContext context) {
        String literal = context.STRING().getText();
        return NODES.textNode(literal.substring(STRING_PREFIX_LENGTH, literal.length() - 1));
    }

    @Override
    public JsonNode visitReferenceValue(ConfigParser.ReferenceValueContext context) {
        Token name = context.NAME().getSymbol();
        JsonNode value = constants.get(name.getText());
        if (value == null) {
            throw ConfigException.semantic(name, "Константа %s не объявлена".formatted(name.getText()));
        }
        return value;
    }

    @Override
    public JsonNode visitDictionaryValue(ConfigParser.DictionaryValueContext context) {
        ObjectNode result = NODES.objectNode();
        for (ConfigParser.EntryContext entry : context.dictionary().entry()) {
            Token name = entry.NAME().getSymbol();
            if (result.has(name.getText())) {
                throw ConfigException.semantic(name, "Повторяющийся ключ %s".formatted(name.getText()));
            }
            result.set(name.getText(), visit(entry.value()));
        }
        return result;
    }
}
