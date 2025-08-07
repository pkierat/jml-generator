package dev.kierat.plugins.jmlgen;

import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.lang.model.util.SimpleElementVisitor14;

import java.util.HashSet;
import java.util.Set;

import static java.util.stream.Collectors.joining;
import static javax.lang.model.element.ElementKind.*;
import static javax.lang.model.element.Modifier.*;

public abstract class TypeElementVisitor
        extends SimpleElementVisitor14<CharSequence, VisitorContext>
        implements ElementVisitor<CharSequence, VisitorContext> {

    public static final String NL = System.lineSeparator();

    protected final ImportCollector importCollector;

    TypeElementVisitor(ImportCollector importCollector) {
        super("");
        this.importCollector = importCollector;
    }

    public static TypeElementVisitor of(ElementKind kind) {
        return switch (kind) {
            case ENUM -> new EnumElementVisitor();
            case RECORD -> new RecordElementVisitor();
            case INTERFACE -> new InterfaceElementVisitor();
            case ANNOTATION_TYPE -> new AnnotationTypeElementVisitor();
            case CLASS -> new ClassElementVisitor();
            default -> throw new IllegalArgumentException("Unknown type element kind");
        };
    }

    public CharSequence visit(TypeMirror typeMirror, VisitorContext context) {
        return typeMirror.accept(importCollector, context);
    }

    @Override
    public CharSequence visitType(TypeElement typeElement, VisitorContext context) {
        TypeElementVisitor visitor = of(typeElement.getKind());
        String indent = context.indentation();
        return new StringBuilder()
                .append(indent).append(visitor.buildTypeHeader(typeElement, context)).append(" {\n")
                .append(indent).append(NL).append(visitor.buildMembers(typeElement, context.indented()))
                .append(indent).append("}\n");
    }

    protected abstract CharSequence buildTypeHeader(TypeElement typeElement, VisitorContext context);

    protected abstract CharSequence buildMembers(TypeElement typeElement, VisitorContext context);

    @Override
    public CharSequence visitVariable(VariableElement variable, VisitorContext context) {
        StringBuilder spec = new StringBuilder();
        if (variable.getKind().isField()) {
            spec.append(visitField(variable, context));
        } else {
            spec.append(visitLocalVariable(variable, context));
        }
        return spec;
    }

    public CharSequence visitField(VariableElement variable, VisitorContext context) {
        StringBuilder spec = new StringBuilder();
        spec.append(context.indentation());

        if (!variable.getModifiers().isEmpty()) {
            spec.append(buildModifiers(variable));
        }

        spec.append(this.visit(variable.asType(), context)).append(" ");
        spec.append(variable.getSimpleName());
        return spec.append(";\n");
    }

    public CharSequence visitLocalVariable(VariableElement variable, VisitorContext context) {
        StringBuilder spec = new StringBuilder();

        if (!variable.getModifiers().isEmpty()) {
            spec.append(buildModifiers(variable));
        }

        return spec.append(visit(variable.asType(), context)).append(" ").append(variable.getSimpleName());
    }

    public boolean isVisitable(Element element, VisitorContext context) {
        return context.configuration().elementFilter().test(element);
    }

    @Override
    public CharSequence visitExecutable(ExecutableElement executable, VisitorContext context) {
        if (executable.getKind() != CONSTRUCTOR && executable.getKind() != METHOD) {
            return "";
        }

        return new StringBuilder().append(
                switch (executable.getKind()) {
                    case CONSTRUCTOR -> visitConstructor(executable, context);
                    case METHOD -> visitMethod(executable, context);
                    default -> "";
                }
        );
    }

    public CharSequence visitConstructor(ExecutableElement executable, VisitorContext context) {
        StringBuilder spec = new StringBuilder(context.indentation());

        if (!executable.getModifiers().isEmpty()) {
            spec.append(buildModifiers(executable));
        }

        spec.append(executable.getEnclosingElement().getSimpleName());

        spec.append("(").append(visitParameters(executable, context)).append(")");

        if (!executable.getThrownTypes().isEmpty()) {
            spec.append(" ").append("throws").append(" ").append(visitThrownTypes(executable, context));
        }

        spec.append(";\n");

        return spec;
    }

    public CharSequence visitMethod(ExecutableElement executable, VisitorContext context) {
        StringBuilder spec = new StringBuilder(context.indentation());

        if (!executable.getModifiers().isEmpty()) {
            spec.append(buildModifiers(executable));
        }

        spec.append(visit(executable.getReturnType(), context)).append(" ");
        spec.append(executable.getSimpleName());

        spec.append("(").append(visitParameters(executable, context)).append(")");

        if (!executable.getThrownTypes().isEmpty()) {
            spec.append(" ").append("throws").append(" ").append(visitThrownTypes(executable, context));
        }

        spec.append(";\n");

        return spec;
    }

    @Override
    public StringBuilder visitTypeParameter(TypeParameterElement e, VisitorContext context) {
        StringBuilder spec = new StringBuilder();
        spec.append(e.getSimpleName());

        if (!e.getBounds().isEmpty()) {
            spec.append(" ").append("extends").append(" ").append(visitTypeParameterBounds(e, context));
        }

        return spec;
    }

    public CharSequence visitTypeParameters(TypeElement type, VisitorContext context) {
        return type.getTypeParameters().stream()
                .map(param -> param.accept(this, context))
                .collect(joining(", ", "<", ">"));
    }

    public CharSequence visitInterfaces(TypeElement type, VisitorContext context) {
        return type.getInterfaces().stream()
                .map(iFace -> visit(iFace, context))
                .collect(joining(", "));
    }

    protected CharSequence buildModifiers(Element element) {
        Set<Modifier> modifiers = new HashSet<>(element.getModifiers());
        modifiers.removeIf(modifier -> !isExplicitModifier(element, modifier));
        if (modifiers.isEmpty()) {
            return "";
        }
        return modifiers.stream()
                .map(Modifier::toString)
                .collect(joining(" ", "", " "));
    }

    protected static boolean isExplicitModifier(Element element, Modifier modifier) {
        return switch (element.getKind()) {
            case ENUM, RECORD -> modifier != STATIC && modifier != ABSTRACT && modifier != FINAL;
            case INTERFACE -> modifier != STATIC && modifier != ABSTRACT;
            case METHOD -> element.getEnclosingElement().getKind() != INTERFACE || modifier != ABSTRACT;
            case RECORD_COMPONENT -> modifier != PUBLIC;
            default -> true;
        };
    }


    public CharSequence visitParameters(ExecutableElement method, VisitorContext context) {
        return method.getParameters().stream()
                .map(p -> p.accept(this, context))
                .collect(joining(", "));
    }

    public CharSequence visitThrownTypes(ExecutableElement method, VisitorContext context) {
        return method.getThrownTypes().stream()
                .map(type -> visit(type, context))
                .collect(joining(", "));
    }

    public CharSequence visitTypeParameterBounds(TypeParameterElement parameter, VisitorContext context) {
        return parameter.getBounds().stream()
                .map(type -> visit(type, context))
                .collect(joining(" & "));
    }

}
