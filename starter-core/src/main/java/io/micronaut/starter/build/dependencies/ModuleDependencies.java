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
package io.micronaut.starter.build.dependencies;

import io.micronaut.core.annotation.Internal;
import io.micronaut.starter.application.generator.GeneratorContext;
import io.micronaut.starter.options.Language;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Combines the dependencies that several features declare on the same module, for a build that lists each module once.
 * The result doesn't depend on the order in which the features add them.
 *
 * @since 5.3.0
 */
@Internal
public final class ModuleDependencies {

    private ModuleDependencies() {
    }

    /**
     * The dependencies of the application on a module become one, and so do those of the tests. It covers all the phases
     * that they cover, has the version that one of them asks for, and excludes only what all of them exclude. The tests
     * have no dependency of their own if the one of the application gives them the same.
     *
     * @param generatorContext The generator context
     * @return The dependencies of the project
     * @throws IllegalArgumentException if the application or the tests need two versions of a module
     */
    @NonNull
    public static List<Dependency> of(@NonNull GeneratorContext generatorContext) {
        Map<Module, List<Dependency>> declarations = generatorContext.getDependencies().stream()
                .map(dependency -> generatorContext.getLanguage() == Language.GROOVY ? onCompileClasspath(dependency) : dependency)
                .sorted(Dependency.COMPARATOR)
                .collect(Collectors.groupingBy(Module::of, LinkedHashMap::new, Collectors.toList()));
        List<Dependency> dependencies = new ArrayList<>();
        declarations.forEach((module, sameModule) -> {
            Dependency dependency = merge(sameModule);
            List<Dependency> inApplication = module.source() == Source.TEST ? declarations.get(module.inApplication()) : null;
            if (inApplication != null) {
                Dependency application = merge(inApplication);
                if (dependency.getVersion() == null) {
                    dependency = dependency.with(dependency.getScope(), application.getVersion(), dependency.getExclusions());
                }
                if (isInherited(application, dependency)) {
                    return;
                }
            }
            dependencies.add(dependency);
        });
        return dependencies.stream().sorted(Dependency.COMPARATOR).toList();
    }

    /**
     * @param listed What the build lists for a module already
     * @param dependency Another dependency on the module
     * @return Whether the build can leave out the dependency, because what it lists excludes nothing that is needed
     * @throws IllegalArgumentException if the dependency asks for another version
     */
    public static boolean isCovered(@NonNull Collection<? extends Coordinate> listed, @NonNull Coordinate dependency) {
        listed.forEach(coordinate -> requireSameVersion(coordinate.getVersion(), dependency));
        return listed.stream().anyMatch(coordinate -> exclusions(dependency).containsAll(exclusions(coordinate)));
    }

    /**
     * @param coordinate A coordinate
     * @return The group and the artifact ID of the module
     */
    @NonNull
    public static String name(@NonNull Coordinate coordinate) {
        return coordinate.getGroupId() + ':' + coordinate.getArtifactId();
    }

    /**
     * The Groovy compiler reads the AST transformations and the visitors from the compile classpath.
     */
    private static Dependency onCompileClasspath(Dependency dependency) {
        Scope scope = dependency.getScope();
        if (!scope.getPhases().contains(Phase.ANNOTATION_PROCESSING)) {
            return dependency;
        }
        return Dependency.of(dependency, scope.getSource() == Source.TEST ? Scope.TEST_COMPILE_ONLY : Scope.COMPILE_ONLY);
    }

    private static Dependency merge(List<Dependency> sameModule) {
        Dependency first = sameModule.get(0);
        Set<String> exclusions = commonExclusions(sameModule);
        return first.with(scope(first, sameModule), version(sameModule), first.getExclusions() == null ? null : first.getExclusions().stream()
                .filter(exclusion -> exclusions.contains(name(exclusion)))
                .sorted(Comparator.comparing(ModuleDependencies::name))
                .toList());
    }

    private static Scope scope(Dependency first, List<Dependency> sameModule) {
        Scope scope = first.getScope();
        if (sameModule.stream().allMatch(dependency -> scope.getPhases().containsAll(dependency.getScope().getPhases()))) {
            return scope;
        }
        // One feature needs the module only to compile, and another one only at runtime
        return scope.getSource() == Source.TEST ? Scope.TEST : Scope.COMPILE;
    }

    /**
     * @return Whether the tests can compile and run with the dependency of the application instead of their own
     */
    private static boolean isInherited(Dependency application, Dependency test) {
        return application.getScope().getPhases().containsAll(Scope.COMPILE.getPhases())
                && Objects.equals(application.getVersion(), test.getVersion())
                && isCovered(List.of(application), test);
    }

    @Nullable
    private static String version(List<Dependency> sameModule) {
        List<Dependency> versions = sameModule.stream()
                .filter(dependency -> dependency.getVersion() != null)
                .sorted((o1, o2) -> o1.getVersion().compareTo(o2.getVersion()))
                .toList();
        if (versions.isEmpty()) {
            return null;
        }
        String version = versions.get(0).getVersion();
        versions.forEach(dependency -> requireSameVersion(version, dependency));
        return version;
    }

    private static void requireSameVersion(@Nullable String version, Coordinate dependency) {
        if (dependency.getVersion() != null && !dependency.getVersion().equals(version)) {
            throw new IllegalArgumentException("The features need %s with the version %s and with %s, but the build can only have one of them".formatted(
                    name(dependency),
                    dependency.getVersion(),
                    version == null ? "the version of the Micronaut platform" : "the version " + version));
        }
    }

    private static Set<String> commonExclusions(List<Dependency> sameModule) {
        Set<String> common = exclusions(sameModule.get(0));
        sameModule.forEach(dependency -> common.retainAll(exclusions(dependency)));
        return common;
    }

    private static Set<String> exclusions(Coordinate coordinate) {
        List<? extends Coordinate> exclusions = null;
        if (coordinate instanceof Dependency dependency) {
            exclusions = dependency.getExclusions();
        } else if (coordinate instanceof DependencyCoordinate dependency) {
            exclusions = dependency.getExclusions();
        }
        Set<String> names = new TreeSet<>();
        if (exclusions != null) {
            exclusions.forEach(exclusion -> names.add(name(exclusion)));
        }
        return names;
    }

    /**
     * A module on one of the classpaths of the application or its tests.
     *
     * @param source The application or the tests
     * @param classpath The phase that has a classpath of its own, or {@code null} for the classpath of the application
     * @param name The group and the artifact ID
     * @param pom Whether the dependency is a bill of materials
     */
    private record Module(Source source, @Nullable Phase classpath, String name, boolean pom) {

        static Module of(Dependency dependency) {
            Scope scope = dependency.getScope();
            Phase classpath = DependencyContext.IS_COMPILE_API_OR_RUNTIME.test(dependency) ? null : scope.getPhases().get(0);
            return new Module(scope.getSource(), classpath, ModuleDependencies.name(dependency), dependency.isPom());
        }

        Module inApplication() {
            return new Module(Source.MAIN, classpath, name, pom);
        }
    }
}
