/*
 * Copyright 2017-2022 original authors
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
package io.micronaut.starter.feature.build.gradle;

import com.fizzed.rocker.RockerModel;
import io.micronaut.context.annotation.Requires;
import io.micronaut.starter.build.gradle.GradleDsl;
import io.micronaut.starter.options.Language;
import io.micronaut.starter.rocker.feature.build.gitignore;
import org.jspecify.annotations.NonNull;
import io.micronaut.core.util.StringUtils;
import io.micronaut.starter.application.ApplicationType;
import io.micronaut.starter.application.generator.GeneratorContext;
import io.micronaut.starter.build.Property;
import io.micronaut.starter.build.RepositoryResolver;
import io.micronaut.starter.build.gradle.GradleBuild;
import io.micronaut.starter.build.gradle.GradleBuildCreator;
import io.micronaut.starter.build.gradle.GradlePlugin;
import io.micronaut.starter.feature.Feature;
import io.micronaut.starter.feature.KotlinSymbolProcessing;
import io.micronaut.starter.feature.MicronautRuntimeFeature;
import io.micronaut.starter.feature.build.BuildFeature;
import io.micronaut.starter.rocker.feature.build.gradle.templates.buildGradle;
import io.micronaut.starter.rocker.feature.build.gradle.templates.genericBuildGradle;
import io.micronaut.starter.rocker.feature.build.gradle.templates.gradleProperties;
import io.micronaut.starter.rocker.feature.build.gradle.templates.scalaCompile;
import io.micronaut.starter.rocker.feature.build.gradle.templates.settingsGradle;
import io.micronaut.starter.options.BuildTool;
import io.micronaut.starter.options.Options;
import io.micronaut.starter.template.BinaryTemplate;
import io.micronaut.starter.template.RockerTemplate;
import io.micronaut.starter.template.RockerWritable;
import io.micronaut.starter.template.Template;
import io.micronaut.starter.template.URLTemplate;
import jakarta.inject.Singleton;

import java.util.*;

@Requires(property = "micronaut.starter.feature.gradle.enabled", value = StringUtils.TRUE, defaultValue = StringUtils.TRUE)
@Singleton
public class Gradle implements BuildFeature {
    public static final boolean DEFAULT_USER_VERSION_CATALOGUE = false;
    protected static final GradlePlugin GROOVY_GRADLE_PLUGIN = GradlePlugin.builder().id("groovy").build();
    protected static final String DEFAULT_VERSION = "0.1";
    private static final String GRADLE = "gradle";
    private static final String DASH = "-";
    private static final String SLASH = "/";
    private static final String GRADLE_9_6_0 = "9.6.0";
    private static final String WRAPPER_JAR = "gradle/wrapper/gradle-wrapper.jar";
    private static final String WRAPPER_PROPS = "gradle/wrapper/gradle-wrapper.properties";
    private static final String GRADLEW = "gradlew";
    private static final String GRADLEW_BAT = "gradlew.bat";

    private static final Map<String, String> GRADLEW_MAP = Map.of(
            GRADLE_9_6_0, GRADLE + SLASH  + GRADLE + DASH + GRADLE_9_6_0 + SLASH + GRADLEW
    );
    private static final Map<String, String> GRADLEW_BAT_MAP = Map.of(
            GRADLE_9_6_0, GRADLE + SLASH  + GRADLE + DASH + GRADLE_9_6_0 + SLASH + GRADLEW_BAT);

    private static final Map<String, String> WRAPPER_JAR_MAP = Map.of(
            GRADLE_9_6_0, GRADLE + SLASH  + GRADLE + DASH + GRADLE_9_6_0 + SLASH + WRAPPER_JAR
    );
    private static final Map<String, String> WRAPPER_PROPS_MAP = Map.of(
            GRADLE_9_6_0, GRADLE + SLASH  + GRADLE + DASH + GRADLE_9_6_0 + SLASH + WRAPPER_PROPS);

    private static final Property PROPERTY_GRADLE_JVMARGS = new Property() {
        @Override
        public String getKey() {
            return "org.gradle.jvmargs";
        }

        @Override
        public String getValue() {
            return "-Xmx4096M";
        }
    };
    protected final GradleBuildCreator dependencyResolver;
    protected final RepositoryResolver repositoryResolver;

    public Gradle(GradleBuildCreator dependencyResolver,
                  RepositoryResolver repositoryResolver) {
        this.dependencyResolver = dependencyResolver;
        this.repositoryResolver = repositoryResolver;
    }

    @Override
    @NonNull
    public String getName() {
        return "gradle";
    }

    @Override
    public void apply(GeneratorContext generatorContext) {
        addGradleInitFiles(generatorContext);
        if (generatorContext.isMicronautFramework()) {
            extraPlugins(generatorContext).forEach(generatorContext::addBuildPlugin);
            GradleBuild build = createBuild(generatorContext);
            addBuildFile(generatorContext, build);
            addGradleProperties(generatorContext);
            addSettingsFile(generatorContext, build);
        } else {
            // the Gitignore default feature only targets the Micronaut framework
            addGitignore(generatorContext);
            generateNoneMicronautFrameworkBuild(generatorContext);
        }
    }

    protected void generateNoneMicronautFrameworkBuild(GeneratorContext generatorContext) {
        GradleBuild build = createBuild(generatorContext);
        RockerModel rockerModel = genericBuildGradle.template(generatorContext.getProject(), build, generatorContext.getFeatures().mainClass().orElse(null), DEFAULT_VERSION, generatorContext.getProject().getPackageName());
        generatorContext.addTemplate("build.gradle",
                new RockerTemplate(Template.ROOT, generatorContext.getBuildTool().getBuildFileName(), rockerModel));
        addSettingsFile(generatorContext, build);
    }

    @Override
    public boolean shouldApply(ApplicationType applicationType,
                               Options options,
                               Set<Feature> selectedFeatures) {
        return options.getBuildTool().isGradle();
    }

    protected void addGradleInitFiles(GeneratorContext generatorContext) {
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        String gradleVersion = GRADLE_9_6_0;
        String gradleJarPath = WRAPPER_JAR_MAP.get(gradleVersion);
        generatorContext.addTemplate("gradleWrapperJar", new BinaryTemplate(Template.ROOT, WRAPPER_JAR, classLoader.getResource(gradleJarPath)));
        String gradlePropertiesPath = WRAPPER_PROPS_MAP.get(gradleVersion);
        generatorContext.addTemplate("gradleWrapperProperties", new URLTemplate(Template.ROOT, WRAPPER_PROPS, classLoader.getResource(gradlePropertiesPath)));
        String gradlewPath = GRADLEW_MAP.get(gradleVersion);
        generatorContext.addTemplate("gradleWrapper", new URLTemplate(Template.ROOT, GRADLEW, classLoader.getResource(gradlewPath), true));
        String gradlewBatPath = GRADLEW_BAT_MAP.get(gradleVersion);
        generatorContext.addTemplate("gradleWrapperBat", new URLTemplate(Template.ROOT, GRADLEW_BAT, classLoader.getResource(gradlewBatPath), false));
    }

    protected List<GradlePlugin> extraPlugins(GeneratorContext generatorContext) {
        if (generatorContext.getFeatures().language().isScala()) {
            return Collections.singletonList(scalaPlugin(generatorContext));
        }
        return (generatorContext.getFeatures().language().isGroovy() || generatorContext.getFeatures().testFramework().isSpock()) ?
                Collections.singletonList(GROOVY_GRADLE_PLUGIN) : Collections.emptyList();
    }

    private static GradlePlugin scalaPlugin(GeneratorContext generatorContext) {
        return GradlePlugin.builder()
                .id("scala")
                .extension(new RockerWritable(scalaCompile.template(
                        generatorContext.getBuildTool().getGradleDsl().orElse(GradleDsl.GROOVY),
                        generatorContext.getFeatures().getTargetJdk())))
                .build();
    }

    protected GradleBuild createBuild(GeneratorContext generatorContext) {
        return dependencyResolver.create(generatorContext, repositoryResolver.resolveRepositories(generatorContext), Gradle.DEFAULT_USER_VERSION_CATALOGUE);
    }

    protected void addBuildFile(GeneratorContext generatorContext, GradleBuild build) {
        generatorContext.addTemplate("build", new RockerTemplate(generatorContext.getBuildTool().getBuildFileName(), buildFile(generatorContext, build)));
    }

    protected RockerModel buildFile(GeneratorContext generatorContext, GradleBuild build) {
        return buildGradle.template(
                generatorContext.getApplicationType(),
                generatorContext.getProject(),
                generatorContext.getFeatures(),
                build
        );
    }

    /**
     * Adds a .gitignore file for projects not using the Micronaut framework.
     * @param generatorContext Generator Context
     * @deprecated For the Micronaut framework the .gitignore file is generated by {@link io.micronaut.starter.feature.Gitignore}. Override {@link io.micronaut.starter.feature.Gitignore#gitIgnore(GeneratorContext)} instead.
     */
    @Deprecated(forRemoval = true, since = "5.1.6")
    protected void addGitignore(GeneratorContext generatorContext) {
        generatorContext.addTemplate("gitignore", new RockerTemplate(Template.ROOT, ".gitignore", gitignore(generatorContext)));
    }

    /**
     * @param generatorContext Generator Context
     * @return The .gitignore template
     * @deprecated Override {@link io.micronaut.starter.feature.Gitignore#gitIgnore(GeneratorContext)} instead.
     */
    @Deprecated(forRemoval = true, since = "5.1.6")
    @SuppressWarnings("java:S1172") // Unused parameter for extensibility
    protected RockerModel gitignore(GeneratorContext generatorContext) {
        return gitignore.template(generatorContext.getFeatures(), generatorContext.getLanguage() == Language.PYTHON);
    }

    protected void addGradleProperties(GeneratorContext generatorContext) {
        generatorContext.addTemplate("projectProperties", new RockerTemplate(Template.ROOT, "gradle.properties", gradleProperties.template(gradleProperties(generatorContext))));
    }

    @NonNull
    protected List<Property> gradleProperties(@NonNull GeneratorContext generatorContext) {
        List<Property> properties = new ArrayList<>(generatorContext.getBuildProperties().getProperties().stream()
                .filter(p -> p.getKey() == null || !p.getKey().equals(MicronautRuntimeFeature.PROPERTY_MICRONAUT_RUNTIME)).toList());
        if (generatorContext.getBuildTool().isGradle() && generatorContext.hasFeature(KotlinSymbolProcessing.class)) {
            properties.add(PROPERTY_GRADLE_JVMARGS);
        }
        return properties;
    }

    protected void addSettingsFile(GeneratorContext generatorContext, GradleBuild build) {
        boolean hasMultiProjectFeature = generatorContext.getFeatures().hasMultiProjectFeature();
        String settingsFile = generatorContext.getBuildTool() == BuildTool.GRADLE ? "settings.gradle" : "settings.gradle.kts";
        generatorContext.addTemplate("gradleSettings", new RockerTemplate(Template.ROOT, settingsFile, settingsGradle.template(generatorContext.getProject(), build, hasMultiProjectFeature, generatorContext.getModuleNames())));
    }

    @Override
    public boolean isGradle() {
        return true;
    }
}

