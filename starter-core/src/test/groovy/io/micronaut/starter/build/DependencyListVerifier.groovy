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
package io.micronaut.starter.build

import groovy.transform.CompileStatic
import groovy.transform.Immutable
import io.micronaut.starter.build.dependencies.Scope

/**
 * Verifies a build that lists each dependency on a line of its own, below a configuration or task.
 */
@CompileStatic
abstract class DependencyListVerifier implements BuildTestVerifier {

    final String template
    final List<Declared> declared

    DependencyListVerifier(String template, List<Declared> declared) {
        this.template = template
        this.declared = declared
    }

    /**
     * @param scope The scope of a dependency
     * @return The name of the configuration or task that holds the dependencies of the scope
     */
    abstract String configuration(Scope scope)

    @Override
    boolean hasAnnotationProcessor(String groupId, String artifactId) {
        hasDependency(groupId, artifactId, Scope.ANNOTATION_PROCESSOR)
    }

    @Override
    boolean hasTestAnnotationProcessor(String groupId, String artifactId) {
        // The tests also run the annotation processors of the application
        hasDependency(groupId, artifactId, Scope.TEST_ANNOTATION_PROCESSOR) || hasAnnotationProcessor(groupId, artifactId)
    }

    @Override
    boolean hasBom(String groupId, String artifactId, Scope scope) {
        declared.any { it.bom && it.groupId == groupId && it.artifactId == artifactId }
    }

    @Override
    boolean hasBom(String groupId, String artifactId, String scope) {
        declared.any { it.bom && it.groupId == groupId && it.artifactId == artifactId }
    }

    @Override
    boolean hasDependency(String groupId, String artifactId, Scope scope) {
        hasDependency(groupId, artifactId, configuration(scope))
    }

    @Override
    boolean hasDependency(String groupId, String artifactId, String scope) {
        declared.any { !it.bom && it.groupId == groupId && it.artifactId == artifactId && it.configuration == scope }
    }

    @Override
    boolean hasDependency(String groupId, String artifactId, Scope scope, String version, boolean isProperty) {
        hasDependency(groupId, artifactId, configuration(scope), version, isProperty)
    }

    @Override
    boolean hasDependency(String groupId, String artifactId, String scope, String version, boolean isProperty) {
        declared.any {
            it.groupId == groupId && it.artifactId == artifactId && it.configuration == scope &&
                    (isProperty ? it.versionName : it.version) == version
        }
    }

    @Override
    boolean hasManagedDependency(String groupId, String artifactId, Scope scope, String versionProperty) {
        // The bill of materials applies to every configuration and task, so the build has no property for the version
        declared.any {
            it.groupId == groupId && it.artifactId == artifactId && it.configuration == configuration(scope) &&
                    it.version == null && it.versionName == null
        }
    }

    @Override
    boolean hasDependency(String groupId, String artifactId) {
        declared.any { !it.bom && it.groupId == groupId && it.artifactId == artifactId }
    }

    @Override
    boolean hasDependency(String artifactId) {
        declared.any { !it.bom && it.artifactId == artifactId }
    }

    @Override
    boolean hasExclusion(String groupId, String artifactId, String excludedGroupId, String excludedArtifactId) {
        declared.any { it.groupId == groupId && it.artifactId == artifactId && it.exclusions.contains("$excludedGroupId:$excludedArtifactId".toString()) }
    }

    @Override
    boolean hasExclusion(String groupId, String artifactId, String excludedGroupId, String excludedArtifactId, Scope scope) {
        declared.any {
            it.groupId == groupId && it.artifactId == artifactId && it.configuration == configuration(scope) &&
                    it.exclusions.contains("$excludedGroupId:$excludedArtifactId".toString())
        }
    }

    @Override
    boolean hasTestResourceDependency(String groupId, String artifactId) {
        false
    }

    @Override
    boolean hasTestResourceDependency(String artifactId) {
        false
    }

    @Override
    boolean hasTestResourceDependencyWithGroupId(String expectedGroupId) {
        false
    }

    @Override
    boolean hasBuildPlugin(String id) {
        false
    }

    @Immutable
    static class Declared {
        String configuration
        String groupId
        String artifactId
        /** The literal version, or {@code null} if the bill of materials or a value of the build defines it. */
        String version
        /** The name of the value or task of the build that holds the version. */
        String versionName
        boolean bom
        List<String> exclusions
    }
}
