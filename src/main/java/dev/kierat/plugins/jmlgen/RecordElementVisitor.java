package dev.kierat.plugins.jmlgen;

import javax.lang.model.element.RecordComponentElement;
import javax.lang.model.element.TypeElement;

import static java.util.function.Predicate.not;
import static java.util.stream.Collectors.joining;
import static javax.lang.model.element.ElementKind.RECORD_COMPONENT;

class RecordElementVisitor extends TypeElementVisitor {

    RecordElementVisitor() {
        this(new ImportCollector());

    }

    RecordElementVisitor(ImportCollector importCollector) {
        super(importCollector);
    }

    @Override
    protected CharSequence buildTypeHeader(TypeElement type, VisitorContext context) {
        StringBuilder spec = new StringBuilder()
                .append(buildModifiers(type))
                .append("record").append(" ").append(type.getSimpleName());

        if (!type.getTypeParameters().isEmpty()) {
            spec.append(visitTypeParameters(type, context));
        }
        spec.append(visitRecordComponents(type, context));
        if (!type.getInterfaces().isEmpty()) {
            spec.append(visitInterfaces(type, context));
        }
        return spec;
    }

    @Override
    protected CharSequence buildMembers(TypeElement typeElement, VisitorContext context) {
        return typeElement.getEnclosedElements().stream()
                .filter(member -> member.getKind() != RECORD_COMPONENT)
                .filter(element -> isVisitable(element, context))
                .map(element -> visit(element, context))
                .filter(not(CharSequence::isEmpty))
                .collect(joining(NL, "", NL));
    }

    private CharSequence visitRecordComponents(TypeElement type, VisitorContext context) {
        return type.getRecordComponents().stream()
                .map(p -> p.accept(this, context))
                .collect(joining(", ", "(", ")"));
    }

    @Override
    public StringBuilder visitRecordComponent(RecordComponentElement component, VisitorContext context) {
        StringBuilder spec = new StringBuilder();

        if (!component.getModifiers().isEmpty()) {
            spec.append(buildModifiers(component));
        }

        return spec
                .append(component.asType().accept(importCollector, context)).append(" ")
                .append(component.getSimpleName());
    }

}