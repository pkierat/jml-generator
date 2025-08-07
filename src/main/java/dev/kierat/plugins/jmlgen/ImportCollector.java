package dev.kierat.plugins.jmlgen;

import javax.lang.model.element.Name;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.*;
import javax.lang.model.util.SimpleTypeVisitor14;
import java.util.*;

import static java.util.stream.Collectors.joining;

public class ImportCollector extends SimpleTypeVisitor14<String, VisitorContext> {

    @Override
    public String visitPrimitive(PrimitiveType t, VisitorContext unused) {
        return t.toString();
    }

    @Override
    public String visitArray(ArrayType t, VisitorContext context) {
        String component = t.getComponentType().accept(this, context);
        return component + "[]";
    }

    @Override
    public String visitDeclared(DeclaredType t, VisitorContext context) {
        TypeElement typeElement = (TypeElement) t.asElement();
        Name qualifiedName = typeElement.getQualifiedName();
        Name simpleName = typeElement.getSimpleName();
        String packageName = getPackageName(qualifiedName.toString(), simpleName.toString());

        // Skip imports from java.lang or same package
        if (!packageName.equals("java.lang") && !packageName.equals(context.packageName())) {
            context.importCollector().accept(qualifiedName.toString());
        }

        StringBuilder result = new StringBuilder(simpleName);

        List<? extends TypeMirror> args = t.getTypeArguments();
        if (!args.isEmpty()) {
            CharSequence unqualifiedArgs = t.getTypeArguments().stream()
                    .map(arg -> arg.accept(this, context))
                    .collect(joining(", ", "<", ">"));
            result.append(unqualifiedArgs);
        }

        return result.toString();
    }

    @Override
    public String visitTypeVariable(TypeVariable t, VisitorContext unused) {
        return t.toString();
    }

    @Override
    public String visitWildcard(WildcardType t, VisitorContext context) {
        StringBuilder sb = new StringBuilder("?");
        if (t.getExtendsBound() != null) {
            sb.append(" extends ").append(t.getExtendsBound().accept(this, context));
        } else if (t.getSuperBound() != null) {
            sb.append(" super ").append(t.getSuperBound().accept(this, context));
        }
        return sb.toString();
    }

    @Override
    public String visitIntersection(IntersectionType t, VisitorContext context) {
        return t.getBounds().stream()
                .map(tm -> tm.accept(this, context))
                .collect(joining(" & "));
    }

    @Override
    public String visitUnion(UnionType t, VisitorContext context) {
        return t.getAlternatives().stream()
                .map(a -> a.accept(this, context))
                .collect(joining(" | "));
    }

    @Override
    public String visitNoType(NoType t, VisitorContext unused) {
        return "void";
    }

    @Override
    protected String defaultAction(TypeMirror e, VisitorContext unused) {
        return e.toString(); // fallback, usually shouldn't happen
    }

    private String getPackageName(String qualifiedName, String simpleName) {
        int lastDot = qualifiedName.lastIndexOf("." + simpleName);
        if (lastDot == -1) return ""; // default package
        return qualifiedName.substring(0, lastDot);
    }
}
