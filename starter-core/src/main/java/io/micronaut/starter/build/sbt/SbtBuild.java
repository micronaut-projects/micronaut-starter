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

import io.micronaut.starter.build.Repository;
import io.micronaut.starter.template.Writable;
import io.micronaut.starter.template.WritableUtils;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Objects;

/**
 * The content of an sbt build.
 *
 * @param scalaVersion The version of Scala
 * @param micronautVersion The version of the Micronaut platform
 * @param micronautScalaVersion The version of Micronaut Scala
 * @param dependencies The dependencies
 * @param compilerPlugins The plugins of the Scala compiler
 * @param plugins The sbt plugins
 * @param repositories The repositories that sbt doesn't use by default
 * @since 5.3.0
 */
public record SbtBuild(@NonNull String scalaVersion,
                       @NonNull String micronautVersion,
                       @NonNull String micronautScalaVersion,
                       @NonNull List<SbtDependency> dependencies,
                       @NonNull List<SbtDependency> compilerPlugins,
                       @NonNull List<SbtPlugin> plugins,
                       @NonNull List<Repository> repositories) {

    /**
     * @return Whether the tests have annotation processors that the application doesn't have
     */
    public boolean hasTestAnnotationProcessors() {
        return dependencies.stream().anyMatch(dependency -> dependency.getConfiguration() == SbtConfiguration.TEST_ANNOTATION_PROCESSOR);
    }

    /**
     * @return The settings of the plugins
     */
    @NonNull
    public String renderPluginSettings() {
        List<Writable> settings = plugins.stream()
                .map(SbtPlugin::extension)
                .filter(Objects::nonNull)
                .toList();
        return WritableUtils.renderWritableList(settings, 4);
    }
}
