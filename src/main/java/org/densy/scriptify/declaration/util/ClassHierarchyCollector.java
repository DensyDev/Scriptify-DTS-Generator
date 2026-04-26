package org.densy.scriptify.declaration.util;

import org.densy.scriptify.api.script.Script;
import org.densy.scriptify.api.script.function.definition.ScriptFunctionDefinition;
import org.densy.scriptify.api.script.module.ScriptInternalModule;
import org.densy.scriptify.api.script.module.export.ScriptExport;
import org.densy.scriptify.api.script.module.export.ScriptValueExport;
import org.densy.scriptify.core.script.module.export.ScriptConstantExport;
import org.densy.scriptify.core.script.module.export.ScriptFunctionDefinitionExport;
import org.densy.scriptify.core.script.module.export.ScriptFunctionExport;
import org.densy.scriptify.declaration.DeclarationGeneratorOptions;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Class hierarchy collector for module declarations.
 */
public class ClassHierarchyCollector {

    private final DeclarationGeneratorOptions options;
    private final Script<?> script;

    public ClassHierarchyCollector(DeclarationGeneratorOptions options, Script<?> script) {
        this.options = options;
        this.script = script;
    }

    /**
     * Collects the entire class hierarchy of the module.
     *
     * @param module            internal script module
     * @param alreadyRegistered already registered classes
     * @return collected classes
     */
    public Set<Class<?>> collect(ScriptInternalModule module, Set<Class<?>> alreadyRegistered) {
        Set<Class<?>> collected = new LinkedHashSet<>();

        for (ScriptExport export : module.getExports()) {
            collectFromExport(export, collected, 0);
        }

        collected.removeAll(alreadyRegistered);
        return collected;
    }

    private void collectFromExport(ScriptExport export, Set<Class<?>> collected, int depth) {
        if (export instanceof ScriptValueExport valueExport) {
            if (valueExport.isClass()) {
                collectFromClass((Class<?>) valueExport.getValue(), collected, depth);
            } else {
                collectClass(valueExport.getValue().getClass(), collected, depth);
            }
        } else if (export instanceof ScriptFunctionDefinitionExport funcExport) {
            collectFromDefinition(funcExport.getDefinition(), collected, depth);
        } else if (export instanceof ScriptFunctionExport funcExport) {
            var definition = script.getFunctionManager()
                    .getFunctionDefinitionFactory()
                    .create(funcExport.getFunction());
            collectFromDefinition(definition, collected, depth);
        } else if (export instanceof ScriptConstantExport constExport) {
            Object value = constExport.getConstant().getValue();
            if (value != null) collectClass(value.getClass(), collected, depth);
        }
    }

    private void collectFromDefinition(ScriptFunctionDefinition definition, Set<Class<?>> collected, int depth) {
        for (var executor : definition.getExecutors()) {
            collectFromType(executor.getMethod().getGenericReturnType(), collected, depth);
            for (var arg : executor.getArguments()) {
                collectFromType(arg.getType(), collected, depth);
            }
        }
    }

    private void collectFromClass(Class<?> clazz, Set<Class<?>> collected, int depth) {
        for (Method method : clazz.getMethods()) {
            if (method.getDeclaringClass() == Object.class) continue;
            collectFromType(method.getGenericReturnType(), collected, depth);
            for (Type param : method.getGenericParameterTypes()) {
                collectFromType(param, collected, depth);
            }
        }
        for (Field field : clazz.getFields()) {
            collectFromType(field.getGenericType(), collected, depth);
        }
    }

    private void collectClass(Class<?> clazz, Set<Class<?>> collected, int depth) {
        if (clazz == null
                || clazz.isPrimitive()
                || clazz == void.class
                || clazz == Void.class
                || clazz.isArray()
                || collected.contains(clazz)
                || isExcluded(clazz)
                || isMappedToTsPrimitive(clazz)) {
            return;
        }

        if (options.getHierarchyMaxDepth() != -1 && depth >= options.getHierarchyMaxDepth()) {
            return;
        }

        collected.add(clazz);

        for (Method method : clazz.getMethods()) {
            if (method.getDeclaringClass() == Object.class) continue;
            collectFromType(method.getGenericReturnType(), collected, depth + 1);
            for (Type param : method.getGenericParameterTypes()) {
                collectFromType(param, collected, depth + 1);
            }
        }
        for (Field field : clazz.getFields()) {
            collectFromType(field.getGenericType(), collected, depth + 1);
        }
    }

    private void collectFromType(Type type, Set<Class<?>> collected, int depth) {
        if (type instanceof Class<?> clazz) {
            collectClass(clazz, collected, depth);
        } else if (type instanceof ParameterizedType pt) {
            collectFromType(pt.getRawType(), collected, depth);
            for (Type arg : pt.getActualTypeArguments()) {
                collectFromType(arg, collected, depth);
            }
        }
    }

    private boolean isExcluded(Class<?> clazz) {
        String packageName = clazz.getPackageName();
        return options.getHierarchyExcludedPackages().stream().anyMatch(packageName::startsWith);
    }

    private boolean isMappedToTsPrimitive(Class<?> clazz) {
        String tsType = JavaToTypeScriptConverter.convert(clazz);
        return !tsType.equals(clazz.getName()) && !tsType.equals(clazz.getSimpleName());
    }
}