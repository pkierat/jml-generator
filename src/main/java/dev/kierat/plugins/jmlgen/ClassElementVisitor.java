package dev.kierat.plugins.jmlgen;

import javax.lang.model.element.TypeElement;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;

import java.util.stream.Collectors;

import static java.util.function.Predicate.not;
import static java.util.stream.Collectors.joining;

class ClassElementVisitor extends TypeElementVisitor {

    ClassElementVisitor() {
        this(new ImportCollector());
    }

    ClassElementVisitor(ImportCollector importCollector) {
        super(importCollector);
    }

    @Override
    protected CharSequence buildTypeHeader(TypeElement type, VisitorContext context) {
        StringBuilder spec = new StringBuilder()
                .append(buildModifiers(type))
                .append("class").append(" ").append(type.getSimpleName());

        if (!type.getTypeParameters().isEmpty()) {
            spec.append(visitTypeParameters(type, context));
        }
        if (hasExplicitSuperclass(type)) {
            spec.append(" ").append("extends").append(" ").append(visitSuperclass(type, context));
        }
        if (!type.getInterfaces().isEmpty()) {
            spec.append(" ").append("implements").append(" ").append(visitInterfaces(type, context));
        }
        if (!type.getPermittedSubclasses().isEmpty()) {
            spec.append(" ").append("permits").append(" ").append(visitPermittedSubclasses(type, context));
        }
        return spec;
    }

    @Override
    protected CharSequence buildMembers(TypeElement typeElement, VisitorContext context) {
        return typeElement.getEnclosedElements().stream()
                .filter(element -> isVisitable(element, context))
                .map(el -> el.accept(this, context))
                .filter(not(CharSequence::isEmpty))
                .collect(joining(NL, "", NL));
    }

    public CharSequence visitSuperclass(TypeElement type, VisitorContext context) {
        return visit(type.getSuperclass(), context);
    }

    private static boolean hasExplicitSuperclass(TypeElement type) {
        TypeMirror superclass = type.getSuperclass();
        return (superclass.getKind() == TypeKind.NONE || superclass.toString().equals("java.lang.Object"));
    }

    public CharSequence visitPermittedSubclasses(TypeElement typeElement, VisitorContext context) {
            return typeElement.getPermittedSubclasses().stream()
                    .map(iFace -> visit(iFace, context))
                    .collect(joining(", "));
    }

}
