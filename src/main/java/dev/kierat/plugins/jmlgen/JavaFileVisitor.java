package dev.kierat.plugins.jmlgen;

import javax.lang.model.element.TypeElement;
import javax.lang.model.util.SimpleElementVisitor14;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static dev.kierat.plugins.jmlgen.TypeElementVisitor.NL;

public class JavaFileVisitor extends SimpleElementVisitor14<CharSequence, VisitorContext> {

    private final VisitorConfiguration configuration;
    private final String packageName;

    public JavaFileVisitor(String packageName, VisitorConfiguration configuration) {
        super("");
        this.packageName = packageName;
        this.configuration = configuration;
    }

    public CharSequence visit(List<? extends TypeElement> roots) {
        StringBuilder spec = new StringBuilder();

        spec.append(visitPackage(packageName));

        Set<String> imports = new HashSet<>();
        VisitorContext context = new VisitorContext(packageName, configuration, imports::add);
        StringBuilder typeSpec = new StringBuilder();
        roots.forEach(root -> typeSpec.append(visitType(root, context)).append(NL));

        if (!imports.isEmpty()) {
            spec.append(visitImports(imports)).append(NL);
        }

        spec.append(typeSpec);

        return spec;
    }

    @Override
    public CharSequence visitType(TypeElement e, VisitorContext context) {
        TypeElementVisitor specBuilder = TypeElementVisitor.of(e.getKind());
        return specBuilder.visit(e, context);
    }

    public CharSequence visitPackage(String packageName) {
        if (packageName == null || packageName.isEmpty()) {
            return "";
        }
        return "package %s;%n%n".formatted(packageName);
    }

    private CharSequence visitImports(Set<String> imports) {
        return imports.stream()
                .map("import %s;"::formatted)
                .collect(Collectors.joining(NL, "", NL));
    }

}
