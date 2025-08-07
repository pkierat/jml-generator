package dev.kierat.plugins.jmlgen;

import javax.lang.model.element.TypeElement;

import java.util.stream.Collectors;

import static java.util.function.Predicate.not;
import static java.util.stream.Collectors.joining;

class InterfaceElementVisitor extends TypeElementVisitor {

    InterfaceElementVisitor() {
        this(new ImportCollector());
    }

    InterfaceElementVisitor(ImportCollector importCollector) {
        super(importCollector);
    }

    @Override
    public CharSequence buildTypeHeader(TypeElement type, VisitorContext context) {
        StringBuilder spec = new StringBuilder()
                .append(buildModifiers(type))
                .append("interface").append(" ").append(type.getSimpleName());

        if (!type.getTypeParameters().isEmpty()) {
            spec.append(visitTypeParameters(type, context));
        }
        if (!type.getInterfaces().isEmpty()) {
            spec.append(" ").append("extends").append(" ").append(visitInterfaces(type, context));
        }
        if (!type.getPermittedSubclasses().isEmpty()) {
            spec.append(" ").append("permits").append(" ").append(visitPermittedSubclasses(type, context));
        }
        return spec;
    }

    @Override
    public CharSequence buildMembers(TypeElement typeElement, VisitorContext context) {
        return typeElement.getEnclosedElements().stream()
                .filter(element -> isVisitable(element, context))
                .map(el -> el.accept(this, context))
                .filter(not(CharSequence::isEmpty))
                .collect(joining(NL, "", NL));
    }

    public CharSequence visitPermittedSubclasses(TypeElement typeElement, VisitorContext context) {
        return typeElement.getPermittedSubclasses().stream()
                .map(iFace -> visit(iFace, context))
                .collect(joining(", "));
    }

}