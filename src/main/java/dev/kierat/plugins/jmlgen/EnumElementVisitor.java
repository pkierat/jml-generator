package dev.kierat.plugins.jmlgen;

import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;

import java.nio.file.Path;
import java.util.stream.Collectors;

import static java.util.function.Predicate.not;
import static javax.lang.model.element.ElementKind.ENUM_CONSTANT;
import static javax.lang.model.element.ElementKind.FIELD;

class EnumElementVisitor extends TypeElementVisitor {

    EnumElementVisitor() {
        this(new ImportCollector());
    }

    EnumElementVisitor(ImportCollector importCollector) {
        super(importCollector);
    }

    @Override
    public CharSequence buildTypeHeader(TypeElement type, VisitorContext context) {
        StringBuilder spec = new StringBuilder()
                .append(buildModifiers(type))
                .append("enum").append(" ").append(type.getSimpleName());

        if (!type.getInterfaces().isEmpty()) {
            spec.append(" ").append("implements").append(" ").append(visitInterfaces(type, context));
        }
        return spec;
    }

    @Override
    public CharSequence buildMembers(TypeElement typeElement, VisitorContext context) {
        StringBuilder spec = new StringBuilder();
        spec.append(visitEnumConstants(typeElement, context));

        spec.append(typeElement.getEnclosedElements().stream()
                .filter(not(EnumElementVisitor::isEnumConstant))
                .filter(element -> isVisitable(element, context))
                .map(el -> visit(el, context))
                .filter(not(CharSequence::isEmpty))
                .collect(Collectors.joining(NL, "", NL)));
        return spec;
    }

    public CharSequence visitEnumConstants(TypeElement typeElement, VisitorContext context) {
        return typeElement.getEnclosedElements().stream()
                .filter(EnumElementVisitor::isEnumConstant)
                .map(member -> visit(member, context))
                .collect(Collectors.joining(",\n", "", ";\n\n"));
    }

    private static boolean isEnumConstant(Element element) {
        return element.getKind() == ENUM_CONSTANT;
    }

    @Override
    public CharSequence visitField(VariableElement element, VisitorContext context) {
        if (isEnumConstant(element)) {
            return visitEnumConstant(element, context);
        } else {
            return super.visitField(element, context);
        }
    }

    public CharSequence visitEnumConstant(VariableElement element, VisitorContext context) {
        return context.indentation() + element.toString();
    }

}
