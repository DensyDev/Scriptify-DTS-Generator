package org.densy.scriptify.declaration.util;

public final class TsImportUtil {

    public static String cleanupImportName(String name) {
        if (name == null || name.isBlank()) {
            return "";
        }

        String cleaned = name.replaceAll("^[^a-zA-Z0-9]+", "")
                .replaceAll("[^a-zA-Z0-9]+", " ");

        StringBuilder result = new StringBuilder();
        String[] words = cleaned.split("\\s+");

        for (int i = 0; i < words.length; i++) {
            String word = words[i].toLowerCase();
            if (i == 0) {
                result.append(word);
            } else {
                if (!word.isEmpty()) {
                    result.append(Character.toUpperCase(word.charAt(0)))
                            .append(word.substring(1));
                }
            }
        }

        return result.toString();
    }
}
