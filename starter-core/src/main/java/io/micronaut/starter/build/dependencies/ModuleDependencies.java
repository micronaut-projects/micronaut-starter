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
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
     * The dependencies of the application on a module have the same version and exclude only what all of them exclude,
     * and so do those of the tests. Dependencies that take any version get the version that another one asks for.
     *
     * @param generatorContext The generator context
     * @return The dependencies of the project, without duplicates
     * @throws IllegalArgumentException if the application or the tests need two versions of a module
     */
    @NonNull
    public static List<Dependency> of(@NonNull GeneratorContext generatorContext) {
        Map<Module, List<Dependency>> declarations = generatorContext.getDependencies().stream()
                .collect(Collectors.groupingBy(Module::of, LinkedHashMap::new, Collectors.toList()));
        List<Dependency> dependencies = new ArrayList<>();
        // removeDuplicates leaves out a dependency of the tests that the application has too, whatever it excludes
        List<Dependency> testsNeedMore = new ArrayList<>();
        declarations.forEach((module, sameModule) -> {
            List<Dependency> application = module.source() == Source.TEST ? declarations.getOrDefault(module.inApplication(), List.of()) : List.of();
            String version = version(sameModule);
            if (version == null) {
                version = version(application);
            }
            Set<String> exclusions = commonExclusions(sameModule);
            boolean needMore = !application.isEmpty() && !exclusions.containsAll(commonExclusions(application));
            for (Dependency dependency : sameModule) {
                (needMore ? testsNeedMore : dependencies).add(dependency.with(version, dependency.getExclusions() == null ? null : dependency.getExclusions()
                        .stream()
                        .filter(exclusion -> exclusions.contains(name(exclusion)))
                        .toList()));
            }
        });
        List<Dependency> result = new ArrayList<>(removeDuplicates(generatorContext, dependencies));
        result.addAll(removeDuplicates(generatorContext, testsNeedMore));
        return result.stream().sorted(Dependency.COMPARATOR).toList();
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

    private static List<Dependency> removeDuplicates(GeneratorContext generatorContext, List<Dependency> dependencies) {
        return generatorContext.removeDuplicates(dependencies, generatorContext.getLanguage(), generatorContext.getBuildTool());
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
