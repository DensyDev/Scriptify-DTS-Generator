package org.densy.scriptify.declaration;

import lombok.Setter;
import org.densy.scriptify.declaration.util.JavaToTypeScriptConverter;

import java.lang.reflect.*;
import java.util.*;

@Setter
public class ScriptTsClassDeclarationGenerator {

    private Map<Class<?>, String> knownClasses = new HashMap<>();

    private String resolveType(Type type) {
        if (type instanceof Class<?> clazz) {
            if (knownClasses.containsKey(clazz)) return knownClasses.get(clazz);
        } else if (type instanceof ParameterizedType pt) {
            if (pt.getRawType() instanceof Class<?> raw && knownClasses.containsKey(raw)) {
                String rawName = knownClasses.get(raw);
                String[] args = Arrays.stream(pt.getActualTypeArguments())
                        .map(this::resolveType)
                        .toArray(String[]::new);
                return rawName + "<" + String.join(", ", args) + ">";
            }
        }
        return JavaToTypeScriptConverter.convert(type);
    }

    public String generate(Class<?> clazz, String indent, String prefix) {
        if (clazz.isEnum()) {
            return generateEnum(clazz, indent, prefix);
        }
        if (clazz.isInterface()) {
            return generateInterface(clazz, indent, prefix);
        }
        return generateClass(clazz, indent, prefix);
    }

    private String generateClass(Class<?> clazz, String indent, String prefix) {
        StringBuilder builder = new StringBuilder();
        builder.append(indent).append(prefix).append("class ")
                .append(clazz.getSimpleName()).append(" {\n");

        // constructors
        for (Constructor<?> constructor : clazz.getConstructors()) {
            builder.append(indent).append("  constructor(");
            builder.append(generateParams(constructor.getGenericParameterTypes(),
                    constructor.getParameters()));
            builder.append(");\n");
        }

        // public fields
        for (Field field : clazz.getFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            builder.append(indent).append("  ");
            if (Modifier.isFinal(field.getModifiers())) builder.append("readonly ");
            builder.append(field.getName()).append(": ")
                    .append(resolveType(field.getGenericType()))
                    .append(";\n");
        }

        // public methods
        for (Method method : clazz.getMethods()) {
            if (method.getDeclaringClass() == Object.class) continue;
            if (Modifier.isStatic(method.getModifiers())) continue;

            builder.append(indent).append("  ")
                    .append(method.getName()).append("(")
                    .append(generateParams(method.getGenericParameterTypes(), method.getParameters()))
                    .append("): ")
                    .append(resolveType(method.getGenericReturnType()))
                    .append(";\n");
        }

        builder.append(indent).append("}");
        return builder.toString();
    }

    private String generateInterface(Class<?> clazz, String indent, String prefix) {
        StringBuilder builder = new StringBuilder();
        builder.append(indent).append(prefix).append("interface ")
                .append(clazz.getSimpleName()).append(" {\n");

        // interface constants and static fields
        for (Field field : clazz.getFields()) {
            builder.append(indent).append("  readonly ")
                    .append(field.getName()).append(": ")
                    .append(resolveType(field.getGenericType()))
                    .append(";\n");
        }

        // interface methods
        for (Method method : clazz.getMethods()) {
            if (method.getDeclaringClass() == Object.class) continue;

            builder.append(indent).append("  ")
                    .append(method.getName()).append("(")
                    .append(generateParams(method.getGenericParameterTypes(), method.getParameters()))
                    .append("): ")
                    .append(resolveType(method.getGenericReturnType()))
                    .append(";\n");
        }

        builder.append(indent).append("}");
        return builder.toString();
    }

    private String generateEnum(Class<?> clazz, String indent, String prefix) {
        StringBuilder builder = new StringBuilder();
        builder.append(indent).append(prefix).append("enum ")
                .append(clazz.getSimpleName()).append(" {\n");

        Object[] constants = clazz.getEnumConstants();
        for (int i = 0; i < constants.length; i++) {
            builder.append(indent).append("  ").append(((Enum<?>) constants[i]).name());
            if (i < constants.length - 1) builder.append(",");
            builder.append("\n");
        }

        builder.append(indent).append("}");
        return builder.toString();
    }

    private String generateParams(Type[] types, Parameter[] parameters) {
        List<String> params = new ArrayList<>();
        for (int i = 0; i < types.length; i++) {
            String name = parameters[i].isNamePresent()
                    ? parameters[i].getName()
                    : "arg" + i;
            params.add(name + ": " + resolveType(types[i]));
        }
        return String.join(", ", params);
    }
}