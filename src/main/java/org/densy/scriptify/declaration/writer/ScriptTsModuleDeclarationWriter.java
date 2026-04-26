package org.densy.scriptify.declaration.writer;

import lombok.Getter;
import org.densy.scriptify.api.script.module.ScriptInternalModule;
import org.densy.scriptify.api.script.module.export.ScriptExport;
import org.densy.scriptify.api.script.module.export.ScriptValueExport;

import java.util.HashMap;
import java.util.Map;

@Getter
public class ScriptTsModuleDeclarationWriter {

    private final ScriptTsExportDeclarationWriter exportWriter;

    public ScriptTsModuleDeclarationWriter(ScriptTsExportDeclarationWriter exportWriter) {
        this.exportWriter = exportWriter;
    }

    public void writeGlobal(StringBuilder builder, ScriptInternalModule module) {
        write(builder, module, "", true);
    }

    public void writeNamed(StringBuilder builder, ScriptInternalModule module) {
        builder.append("declare module \"").append(module.getName()).append("\" {\n");
        write(builder, module, "  ", false);
        builder.append("}\n\n");
    }

    private void write(
            StringBuilder builder,
            ScriptInternalModule module,
            String indent,
            boolean global
    ) {
        Map<Class<?>, String> moduleClasses = collectModuleClasses(module);

        for (ScriptExport export : module.getExports()) {
            exportWriter.write(builder, export, indent, global, moduleClasses);
            builder.append("\n");
        }
    }

    private Map<Class<?>, String> collectModuleClasses(ScriptInternalModule module) {
        Map<Class<?>, String> moduleClasses = new HashMap<>();
        for (ScriptExport export : module.getExports()) {
            if (export instanceof ScriptValueExport valueExport && valueExport.isClass()) {
                Class<?> clazz = (Class<?>) valueExport.getValue();
                moduleClasses.put(clazz, clazz.getSimpleName());
            }
        }
        return moduleClasses;
    }
}