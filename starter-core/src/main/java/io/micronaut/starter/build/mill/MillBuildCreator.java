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

import com.fizzed.rocker.RockerModel;
import io.micronaut.starter.application.Project;
import io.micronaut.starter.application.generator.GeneratorContext;
import io.micronaut.starter.build.MavenCentral;
import io.micronaut.starter.build.MavenLocal;
import io.micronaut.starter.build.Repository;
import io.micronaut.starter.build.dependencies.Coordinate;
import io.micronaut.starter.build.dependencies.Dependency;
import io.micronaut.starter.build.dependencies.MicronautDependencyUtils;
import io.micronaut.starter.build.dependencies.ModuleDependencies;
import io.micronaut.starter.build.dependencies.Source;
import io.micronaut.starter.feature.build.mill.Mill;
import io.micronaut.starter.feature.database.JpaFeature;
import io.micronaut.starter.feature.lang.scala.Scala;
import io.micronaut.starter.options.Language;
import io.micronaut.starter.options.TestFramework;
import io.micronaut.starter.rocker.feature.build.mill.templates.groovyMicronautModule;
import io.micronaut.starter.rocker.feature.build.mill.templates.javaMicronautModule;
import io.micronaut.starter.rocker.feature.build.mill.templates.kotlinMicronautModule;
import io.micronaut.starter.rocker.feature.build.mill.templates.scalaMicronautModule;
import io.micronaut.starter.util.VersionInfo;
import jakarta.inject.Singleton;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Creates the content of a Mill build.
 *
 * @since 5.3.0
 */
@Singleton
public class MillBuildCreator {
    private static final String ARTIFACT_ID_KOTLIN_BOM = "kotlin-bom";
    private static final String ARTIFACT_ID_KSP = "com.google.devtools.ksp.gradle.plugin";

    /**
     * @param generatorContext The generator context
     * @param repositories The repositories of the project
     * @return The content of the build
     */
    @NonNull
    public MillBuild create(@NonNull GeneratorContext generatorContext, @NonNull List<Repository> repositories) {
        List<Dependency> dependencies = new ArrayList<>(ModuleDependencies.of(generatorContext));
        dependencies.addAll(beanDefinitionProcessors(generatorContext.getLanguage()));
        List<MillDependencies> testDependencies = dependencies(generatorContext, dependencies, Source.TEST);
        List<Repository> additionalRepositories = repositories.stream()
                .filter(repository -> !(repository instanceof MavenCentral) && !(repository instanceof MavenLocal))
                .toList();
        return new MillBuild(Mill.MILL_VERSION,
                imports(generatorContext.getLanguage()),
                versions(generatorContext),
                generatorContext.getFeatures().mainClass().orElse(null),
                boms(generatorContext, dependencies, Source.MAIN),
                boms(generatorContext, dependencies, Source.TEST),
                dependencies(generatorContext, dependencies, Source.MAIN),
                testDependencies,
                testModule(generatorContext.getTestFramework()),
                additionalRepositories,
                micronautModule(generatorContext, additionalRepositories, hasAnnotationProcessors(testDependencies)).render());
    }

    @NonNull
    private static List<MillDependency> boms(GeneratorContext generatorContext, List<Dependency> dependencies, Source source) {
        return dependencies.stream()
                .filter(dependency -> dependency.isPom() && dependency.getScope().getSource() == source)
                .map(dependency -> new MillDependency(generatorContext, dependency))
                .sorted(Coordinate.COMPARATOR)
                .toList();
    }

    @NonNull
    private static List<MillDependencies> dependencies(GeneratorContext generatorContext, List<Dependency> dependencies, Source source) {
        Language language = generatorContext.getLanguage();
        Map<MillTask, List<MillDependency>> dependenciesByTask = new EnumMap<>(MillTask.class);
        for (Dependency dependency : dependencies) {
            if (dependency.isPom()) {
                continue;
            }
            MillTask task = MillTask.of(dependency.getScope(), language)
                    .orElseThrow(() -> new IllegalArgumentException("Cannot map the dependency scope: [%s] of %s to a Mill task"
                            .formatted(dependency.getScope().getPhases(), dependency.getArtifactId())));
            if (dependency.getScope().getSource() != source) {
                continue;
            }
            List<Coordinate> listed = Stream.concat(
                            inherited(generatorContext, dependencies, dependency, task),
                            dependenciesByTask.getOrDefault(task, List.of()).stream())
                    .filter(coordinate -> ModuleDependencies.name(coordinate).equals(ModuleDependencies.name(dependency)))
                    .toList();
            if (!ModuleDependencies.isCovered(listed, dependency)) {
                dependenciesByTask.computeIfAbsent(task, k -> new ArrayList<>()).add(new MillDependency(generatorContext, dependency));
            }
        }
        return Arrays.stream(MillTask.values())
                .filter(dependenciesByTask::containsKey)
                .map(task -> new MillDependencies(task,
                        task == MillTask.SCALA_COMPILER_PLUGINS || source == Source.TEST && isInheritedByTests(task),
                        dependenciesByTask.get(task).stream().sorted(Coordinate.COMPARATOR).toList()))
                .toList();
    }

    /**
     * @return The dependencies that the task has already, because the Micronaut module of the build adds them, or because
     * the tests start with the dependencies of the application
     */
    private static Stream<Coordinate> inherited(GeneratorContext generatorContext, List<Dependency> dependencies, Dependency dependency, MillTask task) {
        Stream<Coordinate> micronaut = task == MillTask.SCALA_COMPILER_PLUGINS ? Stream.of(Scala.compilerPlugin(generatorContext)) : Stream.empty();
        if (dependency.getScope().getSource() != Source.TEST || !isInheritedByTests(task)) {
            return micronaut;
        }
        return Stream.concat(micronaut, dependencies.stream()
                .filter(main -> main.getScope().getSource() == Source.MAIN
                        && MillTask.of(main.getScope(), generatorContext.getLanguage()).filter(task::equals).isPresent()));
    }

    /**
     * @param task A task
     * @return Whether the tests start with the dependencies that the application lists in the task
     */
    private static boolean isInheritedByTests(MillTask task) {
        return task == MillTask.ANNOTATION_PROCESSORS || task == MillTask.KOTLIN_SYMBOL_PROCESSORS || task == MillTask.SCALA_COMPILER_PLUGINS;
    }

    private static boolean hasAnnotationProcessors(List<MillDependencies> dependencies) {
        return dependencies.stream().anyMatch(d -> d.task() == MillTask.ANNOTATION_PROCESSORS);
    }

    /**
     * @param language The language of the application
     * @return The dependencies that create the bean definitions when the application and its tests are compiled
     */
    @NonNull
    private static List<Dependency> beanDefinitionProcessors(Language language) {
        return switch (language) {
            case JAVA -> List.of(MicronautDependencyUtils.coreDependency().artifactId("micronaut-inject-java").annotationProcessor().build());
            case KOTLIN -> List.of(MicronautDependencyUtils.coreDependency().artifactId("micronaut-inject-kotlin").annotationProcessor().build());
            case GROOVY -> List.of(
                    MicronautDependencyUtils.coreDependency().artifactId("micronaut-inject-groovy").annotationProcessor().build(),
                    MicronautDependencyUtils.coreDependency().artifactId("micronaut-inject-groovy").testAnnotationProcessor().build());
            // The compiler plugin creates them
            case SCALA -> List.of();
            case PYTHON -> throw unsupported(language);
        };
    }

    @NonNull
    private static List<String> imports(Language language) {
        return switch (language) {
            case JAVA -> List.of("mill.javalib.*");
            case KOTLIN -> List.of("mill.javalib.*", "mill.kotlinlib.*", "mill.kotlinlib.ksp.KspModule");
            case GROOVY -> List.of("mill.groovylib.*", "mill.javalib.*");
            case SCALA -> List.of("mill.scalalib.*");
            case PYTHON -> throw unsupported(language);
        };
    }

    @NonNull
    private static Map<String, String> versions(GeneratorContext generatorContext) {
        Map<String, String> versions = new LinkedHashMap<>();
        switch (generatorContext.getLanguage()) {
            case JAVA -> { }
            case KOTLIN -> {
                versions.put(MillDependency.KOTLIN_VERSION, generatorContext.resolveCoordinate(ARTIFACT_ID_KOTLIN_BOM).getVersion());
                versions.put("kspVersion", generatorContext.resolveCoordinate(ARTIFACT_ID_KSP).getVersion());
            }
            case GROOVY -> versions.put("groovyVersion", VersionInfo.getDependencyVersion("groovy").getValue());
            case SCALA -> {
                versions.put(MillDependency.SCALA_VERSION, Scala.scalaVersion(generatorContext));
                versions.put(MillDependency.MICRONAUT_SCALA_VERSION, Scala.compilerPlugin(generatorContext).getVersion());
            }
            default -> throw unsupported(generatorContext.getLanguage());
        }
        versions.put("micronautVersion", VersionInfo.getMicronautVersion());
        return versions;
    }

    @NonNull
    private static String testModule(TestFramework testFramework) {
        return switch (testFramework) {
            // Kotest runs on the JUnit platform
            case JUNIT, KOTEST -> "TestModule.Junit5";
            case SPOCK -> "TestModule.Spock";
            case PYTEST -> throw new IllegalArgumentException("Mill does not support " + testFramework);
        };
    }

    @NonNull
    private static RockerModel micronautModule(GeneratorContext generatorContext, List<Repository> repositories, boolean testAnnotationProcessors) {
        Project project = generatorContext.getProject();
        String targetJdk = generatorContext.getFeatures().getTargetJdk();
        return switch (generatorContext.getLanguage()) {
            case JAVA -> javaMicronautModule.template(project, repositories, targetJdk, testAnnotationProcessors);
            case KOTLIN -> kotlinMicronautModule.template(project, repositories, targetJdk, generatorContext.isFeaturePresent(JpaFeature.class));
            case GROOVY -> groovyMicronautModule.template(repositories, targetJdk);
            case SCALA -> scalaMicronautModule.template(repositories, targetJdk);
            case PYTHON -> throw unsupported(generatorContext.getLanguage());
        };
    }

    private static IllegalArgumentException unsupported(Language language) {
        return new IllegalArgumentException("Mill does not support " + language);
    }
}
