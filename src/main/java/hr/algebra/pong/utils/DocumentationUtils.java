package hr.algebra.pong.utils;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class DocumentationUtils {

    // Gdje ce se generirati Dokumentacija (Where to genereta Doc ->location)
    private static final String DOC_FOLDER = "doc";
    private static final String DOC_FILE = "documentation.html";
    // where compiled .class files are
    private static final String CLASSES_ROOT = "target/classes";

    public static void generateHtmlDocumentationFile() throws IOException {
        Path classesRoot = Paths.get(CLASSES_ROOT);
        if (!Files.exists(classesRoot)) {
            throw new IOException("Folder with compiled classes not found: " + classesRoot.toAbsolutePath());
        }

        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>\n<html><head><meta charset=\"UTF-8\"><title>Pong documentation</title></head><body>");
        html.append("<h1>Pong – Reflection documentation</h1>");

        // walk through target/classes and find all .class files
        //dodano iz Java.nio.FIle*
        try {
            Files.walk(classesRoot)
                    .filter(path -> path.toString().endsWith(".class"))
                    .forEach(path -> {
                        String className = toClassName(classesRoot, path);
                        // skip anonymous / inner classes if you want (optional)
                        if (className.contains("module-info")) {
                            return;
                        }
                        try {
                            Class<?> clazz = Class.forName(className);
                            appendClassDocumentation(html, clazz);
                        } catch (ClassNotFoundException e) {
                            // ignore missing classes
                        }
                    });
        } catch (IOException e) {
            throw new IOException("Error walking classes directory", e);
        }

        html.append("</body></html>");

        // Potvrdi da Doc folder postoji
        Path docFolder = Paths.get(DOC_FOLDER);
        if (!Files.exists(docFolder)) {
            Files.createDirectories(docFolder);
        }
        Path docFile = docFolder.resolve(DOC_FILE);

        try (BufferedWriter writer = Files.newBufferedWriter(docFile, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            writer.write(html.toString());
        }
    }

    private static String toClassName(Path root, Path classFile) {
        Path relative = root.relativize(classFile);
        String className = relative.toString()
                .replace('\\', '.')
                .replace('/', '.');
        if (className.endsWith(".class")) {
            className = className.substring(0, className.length() - ".class".length());
        }
        return className;
    }

    private static void appendClassDocumentation(StringBuilder html, Class<?> clazz) {
        html.append("<h2>").append(clazz.getName()).append("</h2>");

        // fields
        html.append("<h3>Fields</h3><ul>");
        for (Field field : clazz.getDeclaredFields()) {
            html.append("<li>")
                    .append(field.getType().getSimpleName())
                    .append(" ")
                    .append(field.getName())
                    .append("</li>");
        }
        html.append("</ul>");

        // constructors
        html.append("<h3>Constructors</h3><ul>");
        for (Constructor<?> constructor : clazz.getDeclaredConstructors()) {
            html.append("<li>").append(constructor.toString()).append("</li>");
        }
        html.append("</ul>");

        // methods
        html.append("<h3>Methods</h3><ul>");
        for (Method method : clazz.getDeclaredMethods()) {
            html.append("<li>")
                    .append(method.getReturnType().getSimpleName())
                    .append(" ")
                    .append(method.getName())
                    .append("(");
            Class<?>[] params = method.getParameterTypes();
            for (int i = 0; i < params.length; i++) {
                html.append(params[i].getSimpleName());
                if (i < params.length - 1) {
                    html.append(", ");
                }
            }
            html.append(")</li>");
        }
        html.append("</ul>");
    }
}
