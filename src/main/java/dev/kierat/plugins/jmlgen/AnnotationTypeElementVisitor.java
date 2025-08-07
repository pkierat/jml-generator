package dev.kierat.plugins.jmlgen;

import javax.lang.model.element.TypeElement;

import static java.util.function.Predicate.not;
import static java.util.stream.Collectors.joining;

class AnnotationTypeElementVisitor extends TypeElementVisitor {

    AnnotationTypeElementVisitor() {
        this(new ImportCollector());
    }

    AnnotationTypeElementVisitor(ImportCollector importCollector) {
        super(importCollector);
    }

    @Override
    public CharSequence buildTypeHeader(TypeElement type, VisitorContext context) {
        return new StringBuilder()
                .append(buildModifiers(type))
                .append("@interface").append(" ").append(type.getSimpleName());
    }

    @Override
    public CharSequence buildMembers(TypeElement typeElement, VisitorContext context) {
        return typeElement.getEnclosedElements().stream()
                .filter(element -> isVisitable(element, context))
                .map(el -> el.accept(this, context))
                .filter(not(CharSequence::isEmpty))
                .collect(joining(NL, "", NL));
    }

}
