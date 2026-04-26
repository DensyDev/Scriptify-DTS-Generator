package org.densy.scriptify.declaration.writer;

import lombok.Setter;
import org.densy.scriptify.api.script.Script;
import org.densy.scriptify.api.script.function.definition.ScriptFunctionDefinition;
import org.densy.scriptify.api.script.module.export.ScriptExport;
import org.densy.scriptify.api.script.module.export.ScriptValueExport;
import org.densy.scriptify.core.script.module.export.ScriptConstantExport;
import org.densy.scriptify.core.script.module.export.ScriptFunctionDefinitionExport;
import org.densy.scriptify.core.script.module.export.ScriptFunctionExport;
import org.densy.scriptify.declaration.ScriptTsClassDeclarationGenerator;
import org.densy.scriptify.declaration.util.JavaToTypeScriptConverter;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ScriptTsExportDeclarationWriter {

    private final Script<?> script;
    private final ScriptTsClassDeclarationGenerator classGenerator;
    @Setter
    private Map<Class<?>, String> hierarchyClasses = new HashMap<>();

    public ScriptTsExportDeclarationWriter(Script<?> script, ScriptTsClassDeclarationGenerator classGenerator) {
        this.script = script;
        this.classGenerator = classGenerator;
    }

    private String resolveType(Type type, Map<Class<?>, String> moduleClasses) {
        if (type instanceof Class<?> clazz) {
            if (moduleClasses.containsKey(clazz)) return moduleClasses.get(clazz);
            if (hierarchyClasses.containsKey(clazz)) return hierarchyClasses.get(clazz);
        }
        return JavaToTypeScriptConverter.convert(type);
    }

    public void write(
            StringBuilder builder,
            ScriptExport export,
            String indent,
            boolean global,
            Map<Class<?>, String> moduleClasses
    ) {
        if (export instanceof ScriptValueExport valueExport) {
            writeValue(builder, valueExport, indent, global, moduleClasses);
        } else if (export instanceof ScriptFunctionExport funcExport) {
            ScriptFunctionDefinition definition = script.getFunctionManager()
                    .getFunctionDefinitionFactory()
                    .create(funcExport.getFunction());
            writeFunction(builder, definition, indent, global);
        } else if (export instanceof ScriptFunctionDefinitionExport funcExport) {
            writeFunction(builder, funcExport.getDefinition(), indent, global);
        } else if (export instanceof ScriptConstantExport constExport) {
            writeConstant(builder, constExport, indent, global);
        }
    }

    private void writeValue(
            StringBuilder builder,
            ScriptValueExport export,
            String indent,
            boolean global,
            Map<Class<?>, String> moduleClasses
    ) {
        if (export.isClass()) {
            Class<?> clazz = (Class<?>) export.getValue();
            String prefix = global ? "declare " : "export ";
            builder.append(classGenerator.generate(clazz, indent, prefix)).append("\n");
        } else {
            String prefix = global ? "declare const " : "export const ";
            String tsType = resolveType(export.getValue().getClass(), moduleClasses);
            builder.append(indent).append(prefix)
                    .append(export.getName()).append(": ").append(tsType).append(";\n");
        }
    }

    private void writeFunction(
            StringBuilder builder,
            ScriptFunctionDefinition definition,
            String indent,
            boolean global
    ) {
        String prefix = global ? "declare function " : "export function ";

        for (var executor : definition.getExecutors()) {
            builder.append(indent).append("/**\n")
                    .append(indent).append(" * ").append(definition.getFunction().getName()).append("\n");
            for (var arg : executor.getArguments()) {
                builder.append(indent).append(" * @param ").append(arg.getName())
                        .append(" ").append(arg.isRequired() ? "(required)" : "(optional)").append("\n");
            }
            builder.append(indent).append(" */\n");

            List<String> params = new ArrayList<>();
            for (var arg : executor.getArguments()) {
                String tsType = resolveType(arg.getType(), Map.of());
                params.add(arg.getName()
                        + (arg.isRequired() ? "" : "?")
                        + ": " + tsType);
            }

            String returnType = resolveType(executor.getMethod().getGenericReturnType(), Map.of());
            builder.append(indent).append(prefix)
                    .append(definition.getFunction().getName()).append("(")
                    .append(String.join(", ", params)).append("): ")
                    .append(returnType)
                    .append(";\n");
        }
    }

    private void writeConstant(
            StringBuilder builder,
            ScriptConstantExport export,
            String indent,
            boolean global
    ) {
        String prefix = global ? "declare const " : "export const ";
        Object value = export.getConstant().getValue();
        String tsType = JavaToTypeScriptConverter.convert(value != null ? value.getClass() : null);
        builder.append(indent).append(prefix)
                .append(export.getName()).append(": ").append(tsType).append(";\n");
    }
}