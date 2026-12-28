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

import io.micronaut.starter.build.dependencies.Dependency;
import io.micronaut.starter.build.dependencies.DependencyCoordinate;
import io.micronaut.starter.build.dependencies.MicronautDependencyUtils;
import org.jspecify.annotations.NonNull;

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

    public MillDependency(@NonNull Dependency dependency) {
        super(dependency);
        this.artifact = dependency.getArtifactId();
    }

    /**
     * @param compilerPlugin A plugin of the Scala compiler
     * @param scalaVersion The version of Scala, which is part of the artifact ID of most compiler plugins
     */
    public MillDependency(@NonNull Dependency compilerPlugin, @NonNull String scalaVersion) {
        super(compilerPlugin);
        String artifactId = compilerPlugin.getArtifactId();
        this.artifact = artifactId.endsWith("_" + scalaVersion)
                ? artifactId.substring(0, artifactId.length() - scalaVersion.length()) + "${" + SCALA_VERSION + "()}"
                : artifactId;
    }

    /**
     * @return The Scala expression for the dependency
     */
    @NonNull
    public String toSnippet() {
        StringBuilder snippet = new StringBuilder("mvn\"").append(getGroupId()).append(':').append(artifact);
        if (getVersion() != null) {
            snippet.append(':').append(version());
        }
        snippet.append('"');
        if (getExclusions() != null) {
            for (DependencyCoordinate exclusion : getExclusions()) {
                snippet.append(".exclude(\"").append(exclusion.getGroupId()).append("\" -> \"").append(exclusion.getArtifactId()).append("\")");
            }
        }
        return snippet.toString();
    }

    @NonNull
    private String version() {
        if (MicronautDependencyUtils.GROUP_ID_MICRONAUT_SCALA.equals(getGroupId())) {
            return "$" + MICRONAUT_SCALA_VERSION;
        }
        if (KOTLIN_VERSION_PROPERTY.equals(getVersion())) {
            return "${" + KOTLIN_VERSION + "()}";
        }
        return getVersion();
    }
}
