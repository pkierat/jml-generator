package dev.kierat.plugins.jmlgen;

import javax.lang.model.element.Element;
import javax.lang.model.element.Modifier;
import java.util.function.Predicate;

public interface VisitorConfiguration {

    int DEFAULT_INDENTATION_WIDTH = 4;

    Predicate<Element> elementFilter();

    int indentationWidth();

    static Builder builder() {
        return new Builder();
    }

    class Builder {

        private Predicate<Element> elementFilter = e -> e.getModifiers().contains(Modifier.PUBLIC);
        private int indentationWidth = DEFAULT_INDENTATION_WIDTH;

        public Builder elementFilter(Predicate<Element> filter) {
            this.elementFilter = filter;
            return this;
        }

        public Builder indentationWidth(int width) {
            this.indentationWidth = width;
            return this;
        }

        public VisitorConfiguration build() {
            return new VisitorConfiguration() {
                @Override public Predicate<Element> elementFilter() { return elementFilter; }
                @Override public int indentationWidth() { return indentationWidth; }
            };
        }
    }

}
