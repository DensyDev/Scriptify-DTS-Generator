package org.densy.scriptify.declaration;

import org.densy.scriptify.api.script.Script;
import org.densy.scriptify.api.script.module.ScriptInternalModule;
import org.densy.scriptify.api.script.module.ScriptModule;
import org.densy.scriptify.api.script.module.ScriptModuleManager;
import org.densy.scriptify.declaration.writer.ScriptTsExportDeclarationWriter;
import org.densy.scriptify.declaration.writer.ScriptTsModuleDeclarationWriter;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class ScriptTsDeclarationGenerator {

    private final Script<?> script;
    private final ScriptTsModuleDeclarationWriter moduleWriter;

    public ScriptTsDeclarationGenerator(Script<?> script) {
        this.script = script;
        ScriptTsClassDeclarationGenerator classGenerator = new ScriptTsClassDeclarationGenerator();
        ScriptTsExportDeclarationWriter exportWriter = new ScriptTsExportDeclarationWriter(script, classGenerator);
        this.moduleWriter = new ScriptTsModuleDeclarationWriter(exportWriter);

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

        moduleWriter.writeGlobal(builder, moduleManager.getGlobalModule());

        for (ScriptModule module : moduleManager.getModules().values()) {
            if (module instanceof ScriptInternalModule internalModule) {
                moduleWriter.writeNamed(builder, internalModule);
            }
        }

        return builder.toString();
    }

    public void save(Path path) {
        try {
            Files.writeString(path, generate(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}