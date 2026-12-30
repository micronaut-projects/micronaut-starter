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
package io.micronaut.starter.options;

import org.jspecify.annotations.Nullable;

import java.util.List;

public final class BuildToolUtils {
    public static final List<BuildTool> JVM_BUILD_TOOLS = List.of(BuildTool.GRADLE_KOTLIN, BuildTool.GRADLE, BuildTool.MAVEN, BuildTool.SBT, BuildTool.MILL);

    private BuildToolUtils() {
    }

    public static boolean isGradle(Options options) {
        return BuildTool.valuesGradle().contains(options.getBuildTool());
    }

    /**
     * Some features need a plugin that only exists for Gradle, Maven and Pyronaut, for example to use CRaC, to publish
     * a Docker image or to generate the classes of a gRPC service. The Micronaut plugin for sbt has nothing for them, and
     * there is no Micronaut plugin for Mill.
     *
     * @param buildTool The build tool, or {@code null} if it is not known yet
     * @return Whether the build tool has a plugin for each feature that needs one
     * @since 5.3.0
     */
    public static boolean hasBuildPlugins(@Nullable BuildTool buildTool) {
        return buildTool != BuildTool.SBT && hasMicronautPlugin(buildTool);
    }

    /**
     * Micronaut has a plugin for each build tool except Mill. Among other things it builds native executables, starts
     * test resources and optimizes the application ahead of time.
     *
     * @param buildTool The build tool, or {@code null} if it is not known yet
     * @return Whether there is a Micronaut plugin for the build tool
     * @since 5.3.0
     */
    public static boolean hasMicronautPlugin(@Nullable BuildTool buildTool) {
        return buildTool != BuildTool.MILL;
    }

    /**
     * The Micronaut Gradle plugin adds the server and the test framework to the application. The other build tools of
     * the JVM languages have to list these dependencies.
     *
     * @param buildTool The build tool
     * @return Whether the build has to list the dependencies that the Micronaut Gradle plugin adds
     * @since 5.3.0
     */
    public static boolean listsRuntimeDependencies(BuildTool buildTool) {
        return buildTool == BuildTool.MAVEN || buildTool == BuildTool.SBT || buildTool == BuildTool.MILL;
    }
}
