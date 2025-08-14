package dev.kierat.plugins.jmlgen;

import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.util.TreePath;
import com.sun.source.util.Trees;

import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.*;
import javax.lang.model.util.Elements;
import javax.tools.Diagnostic;
import javax.tools.FileObject;
import javax.tools.JavaFileObject;
import javax.tools.StandardLocation;
import java.io.IOException;
import java.io.Writer;
import java.nio.file.Path;
import java.util.*;

import static java.util.stream.Collectors.groupingBy;
import static javax.lang.model.element.Modifier.PUBLIC;

@SupportedAnnotationTypes("*")
@SupportedSourceVersion(SourceVersion.RELEASE_17)
public class JmlSpecGenerator extends AbstractProcessor {

    public static final String MODE_IN_MEMORY = "in-memory";
    private final Map<SpecFile, List<String>> generatedSpecs = new HashMap<>();

    /**
     * @deprecated To be replaced with {@code Elements.fileObjectOf} once migrated to Java 21.
     */
    @Deprecated(forRemoval = true)
    private Trees trees;

    public record SpecFile(String packageName, String fileName) {
    }

    @Override
    public synchronized void init(ProcessingEnvironment processingEnv) {
        super.init(processingEnv);
        this.trees = Trees.instance(processingEnv);
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {

        VisitorConfiguration config = VisitorConfiguration.builder()
                .elementFilter(this::isElementVisible)
                .build();

        roundEnv.getRootElements().stream()
                .map(TypeElement.class::cast)
                .collect(groupingBy(this::getFileObject))
                .forEach(((fileObject, roots) -> processJavaFile(fileObject, roots, config)));

        if (!MODE_IN_MEMORY.equals(processingEnv.getOptions().get("--mode"))) {
            for (Map.Entry<SpecFile, List<String>> entry : generatedSpecs.entrySet()) {
                SpecFile specFile = entry.getKey();
                List<String> specs = entry.getValue();

                try {
                    writeToFile(specFile.packageName, specFile.fileName, String.join(System.lineSeparator(), specs));
                } catch (Exception e) {
                    processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR,
                            "Failed to write JML file %s: %s".formatted(specFile.fileName, e.getMessage()));
                }
            }
        }
        return false;
    }

    private void processJavaFile(JavaFileObject fileObject, List<TypeElement> roots, VisitorConfiguration config) {
            String packageName = getPackageName(roots.get(0));

            String content = generateJml(roots, packageName, config).toString();

            String javaFileName = Path.of(fileObject.toUri()).getFileName().toString();
            String jmlFileName = javaFileName.replace(".java", ".jml");

            SpecFile specFile = new SpecFile(packageName, jmlFileName);
            generatedSpecs
                    .computeIfAbsent(specFile, file -> new ArrayList<>())
                    .add(content);
    }

    public Map<SpecFile, List<String>> getGeneratedSpecs() {
        return generatedSpecs;
    }

    private JavaFileObject getFileObject(Element element) {

        TreePath path = trees.getPath(element);
        if (path == null) throw new IllegalArgumentException("Unable to find the path for element: "+ element);

        CompilationUnitTree unit = path.getCompilationUnit();
        return unit.getSourceFile();
    }

    private CharSequence generateJml(List<TypeElement> roots, String packageName, VisitorConfiguration config) {
        return new JavaFileVisitor(packageName, config).visit(roots);
    }

    private String getPackageName(TypeElement typeElement) {
        PackageElement packageElement = processingEnv.getElementUtils().getPackageOf(typeElement);
        return packageElement.getQualifiedName().toString();
    }

    private void writeToFile(String packageName, String jmlFileName, CharSequence spec) throws IOException {
        Filer filer = processingEnv.getFiler();
        FileObject file;
        try {
            filer.getResource(StandardLocation.SOURCE_PATH, packageName, jmlFileName);
            return;
        } catch (IOException e) {
            file = filer.createResource(StandardLocation.SOURCE_OUTPUT, packageName, jmlFileName);
        }

        try (Writer writer = file.openWriter()) {
            writer.write(spec.toString());
        }
    }

    private boolean isElementVisible(Element element) {
        return element.getModifiers().contains(PUBLIC)
                && processingEnv.getElementUtils().getOrigin(element) == Elements.Origin.EXPLICIT;
    }

}
