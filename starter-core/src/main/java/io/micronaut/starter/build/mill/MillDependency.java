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
package io.micronaut.starter.build.mill;

import io.micronaut.starter.application.generator.GeneratorContext;
import io.micronaut.starter.build.dependencies.Dependency;
import io.micronaut.starter.build.dependencies.DependencyCoordinate;
import io.micronaut.starter.build.dependencies.Source;
import io.micronaut.starter.feature.lang.scala.Scala;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * A dependency in {@code build.mill}.
 *
 * @since 5.3.0
 */
public final class MillDependency extends DependencyCoordinate {
    /**
     * The name of the member that holds the version of Micronaut Scala in the generated build.
     */
    public static final String MICRONAUT_SCALA_VERSION = "micronautScalaVersion";
    /**
     * The name of the task that returns the version of Kotlin in the generated build.
     */
    public static final String KOTLIN_VERSION = "kotlinVersion";
    /**
     * The name of the task that returns the version of Scala in the generated build.
     */
    public static final String SCALA_VERSION = "scalaVersion";

    private static final String KOTLIN_VERSION_PROPERTY = "${kotlinVersion}";

    private final String artifact;
    @Nullable
    private final String versionExpression;

    /**
     * @param generatorContext The generator context
     * @param dependency The dependency
     */
    public MillDependency(@NonNull GeneratorContext generatorContext, @NonNull Dependency dependency) {
        super(dependency);
        this.artifact = artifact(generatorContext, dependency);
        this.versionExpression = versionExpression(generatorContext, dependency);
    }

    /**
     * @return The Scala expression for the dependency
     */
    @NonNull
    public String toSnippet() {
        StringBuilder snippet = new StringBuilder("mvn\"").append(getGroupId()).append(':').append(artifact);
        if (versionExpression != null) {
            snippet.append(':').append(versionExpression);
        }
        snippet.append('"');
        if (getExclusions() != null) {
            for (DependencyCoordinate exclusion : getExclusions()) {
                snippet.append(".exclude(\"").append(exclusion.getGroupId()).append("\" -> \"").append(exclusion.getArtifactId()).append("\")");
            }
        }
        return snippet.toString();
    }

    private static String artifact(GeneratorContext generatorContext, Dependency dependency) {
        String artifactId = dependency.getArtifactId();
        Optional<MillTask> task = MillTask.of(dependency.getScope(), generatorContext.getLanguage());
        if (task.isEmpty() || task.get() != MillTask.SCALA_COMPILER_PLUGINS) {
            return artifactId;
        }
        // The version of Scala is part of the artifact ID of most compiler plugins
        String scalaVersion = Scala.scalaVersion(generatorContext);
        return artifactId.endsWith("_" + scalaVersion)
                ? artifactId.substring(0, artifactId.length() - scalaVersion.length()) + languageVersion(dependency, SCALA_VERSION)
                : artifactId;
    }

    @Nullable
    private static String versionExpression(GeneratorContext generatorContext, Dependency dependency) {
        String version = dependency.getVersion();
        if (Scala.isMicronautScalaVersion(generatorContext, dependency)) {
            return "$" + MICRONAUT_SCALA_VERSION;
        }
        return KOTLIN_VERSION_PROPERTY.equals(version) ? languageVersion(dependency, KOTLIN_VERSION) : version;
    }

    private static String languageVersion(Dependency dependency, String task) {
        // The module of the tests is inside the one of the application and both have the task, so the name alone is ambiguous
        return dependency.getScope().getSource() == Source.TEST ? "${this." + task + "()}" : "${" + task + "()}";
    }
}
