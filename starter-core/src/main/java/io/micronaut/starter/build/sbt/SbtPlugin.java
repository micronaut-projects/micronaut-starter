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

import io.micronaut.starter.build.BuildPlugin;
import io.micronaut.starter.build.dependencies.Coordinate;
import io.micronaut.starter.build.dependencies.CoordinateResolver;
import io.micronaut.starter.build.dependencies.LookupFailedException;
import io.micronaut.starter.options.BuildTool;
import io.micronaut.starter.template.Writable;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * A plugin in {@code project/plugins.sbt}.
 *
 * @param groupId The group ID of the plugin
 * @param artifactId The artifact ID of the plugin, without the version of sbt it is for
 * @param version The version of the plugin, or {@code null} if it has to be looked up
 * @param extension The settings that the build adds for the plugin
 * @param enabled The names of the plugins that the project has to enable, because sbt doesn't enable them on its own
 * @since 5.3.0
 */
public record SbtPlugin(@NonNull String groupId,
                        @NonNull String artifactId,
                        @Nullable String version,
                        @Nullable Writable extension,
                        @NonNull List<String> enabled) implements BuildPlugin {

    private static final String SBT_2_SUFFIX = "_sbt2_3";

    /**
     * @param groupId The group ID of the plugin
     * @param artifactId The artifact ID of the plugin, without the version of sbt it is for
     * @param extension The settings that the build adds for the plugin
     * @return A plugin with the version from the version catalog
     */
    @NonNull
    public static SbtPlugin of(@NonNull String groupId, @NonNull String artifactId, @Nullable Writable extension) {
        return of(groupId, artifactId, extension, List.of());
    }

    /**
     * @param groupId The group ID of the plugin
     * @param artifactId The artifact ID of the plugin, without the version of sbt it is for
     * @param extension The settings that the build adds for the plugin
     * @param enabled The names of the plugins that the project has to enable
     * @return A plugin with the version from the version catalog
     */
    @NonNull
    public static SbtPlugin of(@NonNull String groupId, @NonNull String artifactId, @Nullable Writable extension, @NonNull List<String> enabled) {
        return new SbtPlugin(groupId, artifactId, null, extension, enabled);
    }

    @Override
    @NonNull
    public BuildTool getBuildTool() {
        return BuildTool.SBT;
    }

    @Override
    @Nullable
    public Writable getExtension() {
        return extension;
    }

    @Override
    public boolean requiresLookup() {
        return version == null;
    }

    @Override
    public BuildPlugin resolved(CoordinateResolver coordinateResolver) {
        String publishedArtifactId = artifactId + SBT_2_SUFFIX;
        Coordinate coordinate = coordinateResolver.resolve(publishedArtifactId)
                .orElseThrow(() -> new LookupFailedException(publishedArtifactId));
        return new SbtPlugin(groupId, artifactId, coordinate.getVersion(), extension, enabled);
    }

    /**
     * @return The line in {@code project/plugins.sbt}
     */
    @NonNull
    public String toSnippet() {
        return "addSbtPlugin(\"%s\" %% \"%s\" %% \"%s\")".formatted(groupId, artifactId, version);
    }
}
