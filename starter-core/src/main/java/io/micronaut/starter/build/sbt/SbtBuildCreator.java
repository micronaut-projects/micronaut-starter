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

import io.micronaut.starter.application.generator.GeneratorContext;
import io.micronaut.starter.build.MavenCentral;
import io.micronaut.starter.build.MavenLocal;
import io.micronaut.starter.build.Repository;
import io.micronaut.starter.feature.lang.scala.Scala;
import io.micronaut.starter.util.VersionInfo;
import jakarta.inject.Singleton;
import org.jspecify.annotations.NonNull;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Creates the content of an sbt build.
 *
 * @since 5.3.0
 */
@Singleton
public class SbtBuildCreator {

    /**
     * @param generatorContext The generator context
     * @param repositories The repositories of the project
     * @return The content of the build
     */
    @NonNull
    public SbtBuild create(@NonNull GeneratorContext generatorContext, @NonNull List<Repository> repositories) {
        Map<Boolean, List<SbtDependency>> dependencies = SbtDependency.listOf(generatorContext)
                .stream()
                .collect(Collectors.partitioningBy(dependency -> dependency.getConfiguration() == SbtConfiguration.COMPILER_PLUGIN));
        List<SbtPlugin> plugins = generatorContext.getBuildPlugins()
                .stream()
                .filter(SbtPlugin.class::isInstance)
                .map(SbtPlugin.class::cast)
                .sorted(Comparator.comparing(SbtPlugin::artifactId))
                .toList();
        List<Repository> additionalRepositories = repositories.stream()
                .filter(repository -> !(repository instanceof MavenCentral) && !(repository instanceof MavenLocal))
                .toList();
        return new SbtBuild(Scala.scalaVersion(generatorContext),
                VersionInfo.getMicronautVersion(),
                Scala.compilerPlugin(generatorContext).getVersion(),
                dependencies.get(false),
                dependencies.get(true),
                plugins,
                additionalRepositories);
    }
}
