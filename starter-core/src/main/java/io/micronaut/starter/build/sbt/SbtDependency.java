/*
 * Copyright 2017-2026 original authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.micronaut.starter.build.sbt;

import io.micronaut.core.order.OrderUtil;
import io.micronaut.starter.application.generator.GeneratorContext;
import io.micronaut.starter.build.dependencies.Coordinate;
import io.micronaut.starter.build.dependencies.Dependency;
import io.micronaut.starter.build.dependencies.DependencyCoordinate;
import io.micronaut.starter.build.dependencies.ModuleDependencies;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A dependency in {@code build.sbt}.
 *
 * @since 5.3.0
 */
public final class SbtDependency extends DependencyCoordinate {
    private static final Comparator<SbtDependency> COMPARATOR = Comparator.<SbtDependency, SbtConfiguration>comparing(SbtDependency::getConfiguration)
            .thenComparing(OrderUtil.COMPARATOR)
            .thenComparing(Coordinate.COMPARATOR);

    private final SbtConfiguration configuration;

    /**
     * @param dependency The dependency
     */
    public SbtDependency(@NonNull Dependency dependency) {
        super(dependency);
        this.configuration = SbtConfiguration.of(dependency.getScope())
                .orElseThrow(() -> new IllegalArgumentException("Cannot map the dependency scope: [%s] of %s to an sbt configuration"
                        .formatted(dependency.getScope().getPhases(), dependency.getArtifactId())));
    }

    @NonNull
    public SbtConfiguration getConfiguration() {
        return configuration;
    }

    /**
     * @return The Scala expression for the dependency
     */
    @NonNull
    public String toSnippet() {
        String module = quote(getGroupId()) + " % " + quote(getArtifactId()) + " % " + version();
        if (isPom()) {
            return "(" + module + ").pomOnly()";
        }
        if (configuration.getConfigurationName() != null) {
            module += " % " + configuration.getConfigurationName();
        }
        String exclusions = exclusions();
        return exclusions.isEmpty() ? module : "(" + module + ")" + exclusions;
    }

    /**
     * @param scalaVersion The version of Scala
     * @return The Scala expression that adds the dependency as a compiler plugin
     */
    @NonNull
    public String toCompilerPluginSnippet(@NonNull String scalaVersion) {
        String scalaVersionSuffix = "_" + scalaVersion;
        boolean crossVersion = getArtifactId().endsWith(scalaVersionSuffix);
        String name = crossVersion ? getArtifactId().substring(0, getArtifactId().length() - scalaVersionSuffix.length()) : getArtifactId();
        String module = quote(getGroupId()) + " % " + quote(name) + " % " + version();
        String modifiers = (crossVersion ? ".cross(CrossVersion.full)" : "") + exclusions();
        return "addCompilerPlugin(" + (modifiers.isEmpty() ? module : "(" + module + ")" + modifiers) + ")";
    }

    /**
     * @param generatorContext The generator context
     * @return The dependencies of the project
     */
    @NonNull
    public static List<SbtDependency> listOf(@NonNull GeneratorContext generatorContext) {
        List<SbtDependency> dependencies = ModuleDependencies.of(generatorContext)
                .stream()
                .map(SbtDependency::new)
                .sorted(Comparator.comparing(SbtDependency::getConfiguration))
                .toList();
        // The tests see everything the application sees, also the provided dependencies, so sbt needs each module once,
        // unless the application excludes something that the tests need
        Map<String, List<SbtDependency>> modules = new LinkedHashMap<>();
        for (SbtDependency dependency : dependencies) {
            String classpath = switch (dependency.configuration) {
                // The tests also run the annotation processors of the application
                case ANNOTATION_PROCESSOR, TEST_ANNOTATION_PROCESSOR -> "annotation processors:";
                case COMPILER_PLUGIN -> "compiler plugins:";
                case AOT_PLUGIN -> "optimizers:";
                default -> "";
            };
            List<SbtDependency> listed = modules.computeIfAbsent(classpath + ModuleDependencies.name(dependency), k -> new ArrayList<>());
            if (!ModuleDependencies.isCovered(listed, dependency)) {
                listed.add(dependency);
            }
        }
        return modules.values().stream().flatMap(List::stream).sorted(COMPARATOR).toList();
    }

    @NonNull
    private String exclusions() {
        if (getExclusions() == null) {
            return "";
        }
        StringBuilder snippet = new StringBuilder();
        for (DependencyCoordinate exclusion : getExclusions()) {
            snippet.append(".exclude(").append(quote(exclusion.getGroupId())).append(", ").append(quote(exclusion.getArtifactId())).append(')');
        }
        return snippet.toString();
    }

    @NonNull
    private String version() {
        // Without a version, it is the one that the Micronaut platform defines
        return quote(getVersion() == null ? "*" : getVersion());
    }

    @NonNull
    private static String quote(String value) {
        return '"' + value + '"';
    }

    @Override
    public boolean equals(Object o) {
        return super.equals(o) && configuration == ((SbtDependency) o).configuration;
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), configuration);
    }
}
