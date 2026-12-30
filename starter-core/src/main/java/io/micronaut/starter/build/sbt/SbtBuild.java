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
import java.util.stream.Collectors;

/**
 * The content of an sbt build.
 *
 * @param scalaVersion The version of Scala
 * @param micronautVersion The version of the Micronaut platform
 * @param dependencies The dependencies
 * @param compilerPlugins The plugins of the Scala compiler
 * @param plugins The sbt plugins
 * @param repositories The repositories that sbt doesn't use by default
 * @since 5.3.0
 */
public record SbtBuild(@NonNull String scalaVersion,
                       @NonNull String micronautVersion,
                       @NonNull List<SbtDependency> dependencies,
                       @NonNull List<SbtDependency> compilerPlugins,
                       @NonNull List<SbtPlugin> plugins,
                       @NonNull List<Repository> repositories) {

    /**
     * @param values Some values
     * @return The Scala expression for a sequence of them
     */
    @NonNull
    public static String seq(@NonNull List<String> values) {
        return values.stream()
                .map(value -> '"' + value.replace("\\", "\\\\").replace("\"", "\\\"") + '"')
                .collect(Collectors.joining(", ", "Seq(", ")"));
    }

    /**
     * @return The plugins that the project enables, because sbt doesn't enable them on its own
     */
    @NonNull
    public String enabledPlugins() {
        return plugins.stream()
                .flatMap(plugin -> plugin.enabled().stream())
                .collect(Collectors.joining(", "));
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
