package org.densy.scriptify.declaration;

import org.densy.scriptify.api.script.Script;
import org.densy.scriptify.api.script.module.ScriptInternalModule;
import org.densy.scriptify.api.script.module.ScriptModule;
import org.densy.scriptify.api.script.module.ScriptModuleManager;
import org.densy.scriptify.api.script.module.export.ScriptExport;
import org.densy.scriptify.api.script.module.export.ScriptValueExport;
import org.densy.scriptify.declaration.util.ClassHierarchyCollector;
import org.densy.scriptify.declaration.writer.ScriptTsExportDeclarationWriter;
import org.densy.scriptify.declaration.writer.ScriptTsModuleDeclarationWriter;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class ScriptTsDeclarationGenerator {

    private final Script<?> script;
    private final DeclarationGeneratorOptions options;
    private final ScriptTsModuleDeclarationWriter moduleWriter;
    private final ScriptTsClassDeclarationGenerator classGenerator;
    private final ClassHierarchyCollector hierarchyCollector;

    public ScriptTsDeclarationGenerator(Script<?> script) {
        this(script, DeclarationGeneratorOptions.builder().build());
    }

    public ScriptTsDeclarationGenerator(Script<?> script, DeclarationGeneratorOptions options) {
        this.script = script;
        this.options = options;
        this.classGenerator = new ScriptTsClassDeclarationGenerator();
        ScriptTsExportDeclarationWriter exportWriter =
                new ScriptTsExportDeclarationWriter(script, classGenerator);
        this.moduleWriter = new ScriptTsModuleDeclarationWriter(exportWriter);
        this.hierarchyCollector = new ClassHierarchyCollector(options, script);
    }

    protected String getHeader() {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("header.txt")) {
            if (is == null) {
                throw new IllegalStateException("Resource header.txt not found");
            }
            return new String(is.readAllBytes(), StandardCharsets.UTF_8) + "\n\n";
        } catch (Exception e) {
            throw new RuntimeException("Failed to load header", e);
        }
    }

    public String generate() {
        StringBuilder builder = new StringBuilder(getHeader());
        ScriptModuleManager moduleManager = script.getModuleManager();

        // collect all modules to process
        List<ScriptInternalModule> allModules = new ArrayList<>();
        allModules.add(moduleManager.getGlobalModule());
        for (ScriptModule module : moduleManager.getModules().values()) {
            if (module instanceof ScriptInternalModule im) allModules.add(im);
        }

        Map<Class<?>, String> knownClasses = new LinkedHashMap<>();

        Set<Class<?>> registered = collectRegisteredClasses(allModules);
        for (Class<?> clazz : registered) {
            knownClasses.put(clazz, clazz.getSimpleName());
        }

        if (options.isGenerateClassHierarchy()) {
            Set<Class<?>> hierarchy = new LinkedHashSet<>();
            for (ScriptInternalModule module : allModules) {
                hierarchy.addAll(hierarchyCollector.collect(module, registered));
            }
            for (Class<?> clazz : hierarchy) {
                knownClasses.put(clazz, clazz.getSimpleName());
            }

            classGenerator.setKnownClasses(knownClasses);
            moduleWriter.getExportWriter().setHierarchyClasses(knownClasses);

            if (!hierarchy.isEmpty()) {
                builder.append("// --- Generated class hierarchy ---\n\n");
                for (Class<?> clazz : hierarchy) {
                    builder.append(classGenerator.generate(clazz, "", "declare ")).append("\n\n");
                }
            }
        } else {
            classGenerator.setKnownClasses(knownClasses);
            moduleWriter.getExportWriter().setHierarchyClasses(knownClasses);
        }

        // generate global and internal modules
        if (!moduleManager.getGlobalModule().getExports().isEmpty()) {
            builder.append("// --- Generated global internal module ---\n\n");
        }
        moduleWriter.writeGlobal(builder, moduleManager.getGlobalModule());

        for (ScriptModule module : moduleManager.getModules().values()) {
            if (module instanceof ScriptInternalModule internalModule) {
                builder.append("// --- Generated internal module \"")
                        .append(internalModule.getName())
                        .append("\" ---\n\n");
                moduleWriter.writeNamed(builder, internalModule);
            }
        }

        return builder.toString();
    }

    private Set<Class<?>> collectRegisteredClasses(List<ScriptInternalModule> modules) {
        Set<Class<?>> registered = new HashSet<>();
        for (ScriptInternalModule module : modules) {
            for (ScriptExport export : module.getExports()) {
                if (export instanceof ScriptValueExport ve && ve.isClass()) {
                    registered.add((Class<?>) ve.getValue());
                }
            }
        }
        return registered;
    }

    public void save(Path path) {
        try {
            Files.writeString(path, generate(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}