package org.densy.scriptify.declaration;

import lombok.Builder;
import lombok.Getter;

import java.util.HashSet;
import java.util.Set;

/**
 * Options for the declaration generator.
 */
@Builder
@Getter
public class DeclarationGeneratorOptions {

    @Builder.Default
    private boolean generateClassHierarchy = false;

    @Builder.Default
    private Set<String> hierarchyExcludedPackages = new HashSet<>(Set.of(
            "java.lang",
            "java.io",
            "java.nio"
    ));

    @Builder.Default
    private int hierarchyMaxDepth = 2;
}