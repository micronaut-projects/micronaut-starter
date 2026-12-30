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
package io.micronaut.starter.feature.build.sbt;

import io.micronaut.context.annotation.Requires;
import io.micronaut.core.util.StringUtils;
import io.micronaut.starter.application.ApplicationType;
import io.micronaut.starter.application.generator.GeneratorContext;
import io.micronaut.starter.build.RepositoryResolver;
import io.micronaut.starter.build.sbt.SbtBuild;
import io.micronaut.starter.build.sbt.SbtBuildCreator;
import io.micronaut.starter.build.sbt.SbtPlugin;
import io.micronaut.starter.feature.Feature;
import io.micronaut.starter.feature.build.BuildFeature;
import io.micronaut.starter.feature.build.MicronautAot;
import io.micronaut.starter.feature.graalvm.GraalVM;
import io.micronaut.starter.feature.lang.scala.Scala;
import io.micronaut.starter.feature.testresources.TestResources;
import io.micronaut.starter.feature.testresources.TestResourcesAdditionalModulesProvider;
import io.micronaut.starter.feature.validation.ConfigurationValidationBlock;
import io.micronaut.starter.feature.validation.ConfigurationValidationProvider;
import io.micronaut.starter.options.BuildTool;
import io.micronaut.starter.options.Options;
import io.micronaut.starter.rocker.feature.build.sbt.templates.buildSbt;
import io.micronaut.starter.rocker.feature.build.sbt.templates.pluginsSbt;
import io.micronaut.starter.rocker.feature.build.sbt.templates.sbtMicronaut;
import io.micronaut.starter.template.RockerTemplate;
import io.micronaut.starter.template.RockerWritable;
import io.micronaut.starter.template.StringTemplate;
import io.micronaut.starter.template.Template;
import io.micronaut.starter.template.URLTemplate;
import jakarta.inject.Singleton;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Set;

/**
 * Generates an <a href="https://www.scala-sbt.org">sbt</a> build.
 *
 * @since 5.3.0
 */
@Requires(property = "micronaut.starter.feature.sbt.enabled", value = StringUtils.TRUE, defaultValue = StringUtils.TRUE)
@Singleton
public class Sbt implements BuildFeature {
    /**
     * The version of sbt, and of the {@code sbt} script in the resources.
     */
    public static final String SBT_VERSION = "2.1.4";
    public static final String SBT_DOCS_URL = "https://www.scala-sbt.org/2.x/docs/en/";

    public static final String MICRONAUT_SBT_PLUGIN_DOCS_URL = Scala.MICRONAUT_SCALA_DOCS_URL + "#sbtPlugin";

    private static final String SBT_SCRIPT = "sbt";

    protected final SbtBuildCreator sbtBuildCreator;
    protected final RepositoryResolver repositoryResolver;
    protected final ConfigurationValidationProvider configurationValidationProvider;

    public Sbt(SbtBuildCreator sbtBuildCreator,
               RepositoryResolver repositoryResolver,
               ConfigurationValidationProvider configurationValidationProvider) {
        this.sbtBuildCreator = sbtBuildCreator;
        this.repositoryResolver = repositoryResolver;
        this.configurationValidationProvider = configurationValidationProvider;
    }

    @Override
    @NonNull
    public String getName() {
        return "sbt";
    }

    @Override
    public void apply(GeneratorContext generatorContext) {
        addSbtScript(generatorContext);
        generatorContext.addBuildPlugin(SbtPlugin.of("com.github.sbt.junit", "sbt-jupiter-interface", null));
        generatorContext.addBuildPlugin(micronautPlugin(generatorContext));
        generatorContext.addHelpLink("sbt documentation", SBT_DOCS_URL);
        generatorContext.addHelpLink("Micronaut sbt plugin documentation", MICRONAUT_SBT_PLUGIN_DOCS_URL);

        SbtBuild build = sbtBuildCreator.create(generatorContext, repositoryResolver.resolveRepositories(generatorContext));
        generatorContext.addTemplate("build", new RockerTemplate(generatorContext.getBuildTool().getBuildFileName(),
                buildSbt.template(generatorContext.getProject(), generatorContext.getFeatures(), build)));
        generatorContext.addTemplate("sbtPlugins", new RockerTemplate("project/plugins.sbt", pluginsSbt.template(build)));
        generatorContext.addTemplate("sbtProperties", new StringTemplate("project/build.properties", "sbt.version=" + SBT_VERSION + "\n"));
    }

    /**
     * @param generatorContext The generator context
     * @return The Micronaut plugin with the settings for the features of the application
     */
    @NonNull
    protected SbtPlugin micronautPlugin(@NonNull GeneratorContext generatorContext) {
        boolean nativeImage = generatorContext.isFeaturePresent(GraalVM.class);
        ConfigurationValidationBlock validation = configurationValidationProvider.configurationValidation(generatorContext);
        List<String> testResourcesModules = generatorContext.getFeatures().getFeatures().stream()
                .filter(TestResourcesAdditionalModulesProvider.class::isInstance)
                .map(TestResourcesAdditionalModulesProvider.class::cast)
                .flatMap(feature -> feature.getTestResourcesAdditionalModules(generatorContext).stream())
                .distinct()
                .sorted()
                .toList();
        return SbtPlugin.of("io.micronaut.scala",
                "sbt-micronaut",
                new RockerWritable(sbtMicronaut.template(validation == null || !Boolean.FALSE.equals(validation.enabled()),
                        generatorContext.isFeaturePresent(MicronautAot.class),
                        generatorContext.isFeaturePresent(TestResources.class),
                        testResourcesModules,
                        nativeImage)),
                // The plugin for native executables comes with the one of Micronaut
                nativeImage ? List.of("MicronautPlugin", "NativeImagePlugin") : List.of("MicronautPlugin"));
    }

    protected void addSbtScript(GeneratorContext generatorContext) {
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        // There is no script for Windows: sbt.bat needs an sbt that is installed, while this one downloads what it needs
        generatorContext.addTemplate("sbtScript", new URLTemplate(Template.ROOT, SBT_SCRIPT, classLoader.getResource("sbt/" + SBT_SCRIPT), true));
    }

    @Override
    public boolean shouldApply(ApplicationType applicationType, Options options, Set<Feature> selectedFeatures) {
        return supports(options.getBuildTool());
    }

    @Override
    public boolean supports(BuildTool buildTool) {
        return buildTool == BuildTool.SBT;
    }
}
