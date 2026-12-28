package io.micronaut.starter.build


import io.micronaut.starter.build.dependencies.Scope

/**
 * You can get an instance via {@link io.micronaut.starter.build.BuildTestUtil}.
 */
interface BuildTestVerifier {

    boolean hasAnnotationProcessor(String groupId, String artifactId)

    boolean hasTestAnnotationProcessor(String groupId, String artifactId)

    boolean hasBom(String groupId, String artifactId, Scope scope)

    boolean hasBom(String groupId, String artifactId, String scope)

    boolean hasDependency(String groupId, String artifactId, Scope scope)

    boolean hasDependency(String groupId, String artifactId, String scope)

    boolean hasDependency(String groupId, String artifactId, Scope scope, String version, boolean isProperty)

    boolean hasDependency(String groupId, String artifactId, String scope, String version, boolean isProperty)

    /**
     * @param versionProperty The property with the version, for a build that can't use the bill of materials in the scope
     * @return Whether the build has the dependency with the version that the bill of materials defines
     */
    default boolean hasManagedDependency(String groupId, String artifactId, Scope scope, String versionProperty) {
        hasDependency(groupId, artifactId, scope, versionProperty, true)
    }

    boolean hasDependency(String groupId, String artifactId)

    boolean hasExclusion(String groupId, String artifactId, String excludedGroupId, String excludedArtifactId)

    boolean hasExclusion(String groupId, String artifactId, String excludedGroupId, String excludedArtifactId, Scope scope)

    boolean hasTestResourceDependency(String groupId, String artifactId)

    boolean hasTestResourceDependency(String artifactId)

    boolean hasDependency(String artifactId)

    boolean hasTestResourceDependencyWithGroupId(String expectedGroupId)

    boolean hasBuildPlugin(String id)
}
