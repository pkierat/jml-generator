package dev.kierat.plugins.jmlgen;

import java.util.function.Consumer;

public record VisitorContext(String packageName,
                             VisitorConfiguration configuration,
                             Consumer<String> importCollector,
                             int indentationLevel) {

    public VisitorContext(String packageName, VisitorConfiguration config, Consumer<String> importCollector) {
        this(packageName, config, importCollector, 0);
    }

    VisitorContext indented() {
        return new VisitorContext(packageName, configuration, importCollector, indentationLevel + 1);
    }

    public String indentation() {
        return " ".repeat(configuration.indentationWidth() * indentationLevel);
    }



}
