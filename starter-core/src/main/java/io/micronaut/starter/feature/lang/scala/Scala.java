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
package io.micronaut.starter.feature.lang.scala;

import io.micronaut.context.annotation.Requires;
import io.micronaut.core.util.StringUtils;
import io.micronaut.starter.application.ApplicationType;
import io.micronaut.starter.application.generator.GeneratorContext;
import io.micronaut.starter.build.dependencies.Coordinate;
import io.micronaut.starter.build.dependencies.Dependency;
import io.micronaut.starter.build.dependencies.MicronautDependencyUtils;
import io.micronaut.starter.build.dependencies.Scope;
import io.micronaut.starter.feature.ApplicationFeature;
import io.micronaut.starter.feature.Feature;
import io.micronaut.starter.feature.FeatureContext;
import io.micronaut.starter.feature.LanguageSpecificFeature;
import io.micronaut.starter.feature.lang.LanguageFeature;
import io.micronaut.starter.options.BuildTool;
import io.micronaut.starter.options.Language;
import io.micronaut.starter.options.Options;
import jakarta.inject.Singleton;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Set;

/**
 * Adds support for Scala 3 with <a href="https://github.com/micronaut-projects/micronaut-scala">Micronaut Scala</a>.
 *
 * @since 5.3.0
 */
@Requires(property = "micronaut.starter.feature.scala.enabled", value = StringUtils.TRUE, defaultValue = StringUtils.TRUE)
@Singleton
public class Scala implements LanguageFeature, LanguageSpecificFeature {
    public static final String MICRONAUT_SCALA_DOCS_URL = "https://micronaut-projects.github.io/micronaut-scala/latest/guide/";

    private static final String ARTIFACT_ID_SCALA_LIBRARY = "scala3-library_3";
    private static final String ARTIFACT_ID_PREFIX_MICRONAUT_INJECT_SCALA = "micronaut-inject-scala_";
    private static final String ARTIFACT_ID_MICRONAUT_RUNTIME_SCALA = "micronaut-runtime-scala";

    protected final List<ScalaApplicationFeature> applicationFeatures;

    public Scala(List<ScalaApplicationFeature> applicationFeatures) {
        this.applicationFeatures = applicationFeatures;
    }

    /**
     * @param generatorContext Generator context
     * @return The version of Scala that the application uses
     */
    @NonNull
    public static String scalaVersion(@NonNull GeneratorContext generatorContext) {
        return generatorContext.resolveCoordinate(ARTIFACT_ID_SCALA_LIBRARY).getVersion();
    }

    /**
     * The compiler plugin is published for each Scala version, so its artifact ID contains the version of the compiler.
     *
     * @param generatorContext Generator context
     * @return The coordinate of the Scala compiler plugin that does the work of Micronaut's annotation processors
     */
    @NonNull
    public static Coordinate compilerPlugin(@NonNull GeneratorContext generatorContext) {
        return generatorContext.resolveCoordinate(ARTIFACT_ID_PREFIX_MICRONAUT_INJECT_SCALA + scalaVersion(generatorContext));
    }

    /**
     * @param generatorContext Generator context
     * @param dependency A dependency
     * @return Whether it is a module of Micronaut Scala with the version that the Scala application uses
     */
    public static boolean isMicronautScalaVersion(@NonNull GeneratorContext generatorContext, @NonNull Dependency dependency) {
        return generatorContext.getLanguage() == Language.SCALA
                && MicronautDependencyUtils.GROUP_ID_MICRONAUT_SCALA.equals(dependency.getGroupId())
                && compilerPlugin(generatorContext).getVersion().equals(dependency.getVersion());
    }

    @Override
    @NonNull
    public String getName() {
        return "scala";
    }

    @Override
    public void processSelectedFeatures(FeatureContext featureContext) {
        if (!featureContext.isPresent(ApplicationFeature.class)) {
            applicationFeatures.stream()
                    .filter(f -> !f.isVisible() && f.supports(featureContext.getApplicationType()))
                    .findFirst()
                    .ifPresent(featureContext::addFeature);
        }
    }

    @Override
    public void apply(GeneratorContext generatorContext) {
        generatorContext.addHelpLink("Micronaut Scala documentation", MICRONAUT_SCALA_DOCS_URL);
        addDependencies(generatorContext);
    }

    protected void addDependencies(GeneratorContext generatorContext) {
        if (generatorContext.getBuildTool() == BuildTool.SBT) {
            // sbt adds the Scala library, and the Micronaut sbt plugin the rest
            return;
        }
        if (generatorContext.getBuildTool().isGradle()) {
            // Mill adds the Scala library on its own
            generatorContext.addDependency(Dependency.builder()
                    .lookupArtifactId(ARTIFACT_ID_SCALA_LIBRARY)
                    .compile());
        }
        generatorContext.addDependency(Dependency.builder()
                .lookupArtifactId(compilerPlugin(generatorContext).getArtifactId())
                .scope(Scope.SCALA_COMPILER_PLUGIN));
        generatorContext.addDependency(MicronautDependencyUtils.scalaDependency()
                .lookupArtifactId(ARTIFACT_ID_MICRONAUT_RUNTIME_SCALA)
                .runtime());
    }

    @Override
    public boolean isScala() {
        return true;
    }

    @Override
    public Language getRequiredLanguage() {
        return Language.SCALA;
    }

    @Override
    public boolean shouldApply(ApplicationType applicationType, Options options, Set<Feature> selectedFeatures) {
        return options.getLanguage() == Language.SCALA;
    }
}
