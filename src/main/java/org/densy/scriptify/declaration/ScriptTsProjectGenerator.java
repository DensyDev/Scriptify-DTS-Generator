package org.densy.scriptify.declaration;

import org.densy.scriptify.api.script.Script;
import org.densy.scriptify.api.script.module.ScriptModule;
import org.densy.scriptify.declaration.util.TsImportUtil;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Generator for TypeScript/JavaScript project with declarations.
 */
public class ScriptTsProjectGenerator {

    /**
     * JavaScript language.
     */
    public static final String JAVASCRIPT = "javascript";
    /**
     * TypeScript language.
     */
    public static final String TYPESCRIPT = "typescript";

    /**
     * Type Script config with types declarations support.
     */
    public static final String TYPE_SCRIPT_CONFIG = """
            {
                "compilerOptions": {
                    "checkJs": true,
                    "allowJs": true,
                    "typeRoots": ["./types"]
                }
            }
            """;

    private final Script<?> script;
    private final ScriptTsDeclarationGenerator generator;

    public ScriptTsProjectGenerator(Script<?> script) {
        this(script, DeclarationGeneratorOptions.builder().build());
    }

    public ScriptTsProjectGenerator(Script<?> script, DeclarationGeneratorOptions options) {
        this.generator = new ScriptTsDeclarationGenerator(script, options);
        this.script = script;
    }

    /**
     * Generates TS projects with tsconfig with declarations support.
     *
     * @param path Path of generated project
     */
    public void generate(Path path) {
        this.generate(path, JAVASCRIPT);
    }

    /**
     * Generates TS projects with tsconfig with declarations support.
     *
     * @param path Path of generated project
     * @param language Scripting language (JavaScript and TypeScript supported)
     */
    public void generate(Path path, String language) {
        Path src = path.resolve("src");
        Path types = path.resolve("types");

        if (!path.toFile().exists()) {
            path.toFile().mkdirs();
            if (!src.toFile().exists()) {
                src.toFile().mkdirs();
            }
            if (!types.toFile().exists()) {
                types.toFile().mkdirs();
            }
        }

        String extension = switch (language.toLowerCase()) {
            case JAVASCRIPT -> "js";
            case TYPESCRIPT -> "ts";
            default -> throw new IllegalArgumentException("Unknown language " + language);
        };

        String declaration = generator.generate();
        try {
            Files.writeString(types.resolve("types.d.ts"), declaration);
            Files.writeString(src.resolve("index." + extension), generateImports());
            Files.writeString(path.resolve("tsconfig.json"), TYPE_SCRIPT_CONFIG);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Generates imports template for script.
     */
    private String generateImports() {
        StringBuilder builder = new StringBuilder();

        for (ScriptModule module : script.getModuleManager().getModules().values()) {
            builder.append("import * as ")
                    .append(TsImportUtil.cleanupImportName(module.getName()))
                    .append(" from \"")
                    .append(module.getName())
                    .append("\";\n");
        }

        return builder.toString();
    }
}
