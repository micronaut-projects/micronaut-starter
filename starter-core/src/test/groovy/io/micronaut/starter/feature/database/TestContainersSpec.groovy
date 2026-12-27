package io.micronaut.starter.feature.database

import io.micronaut.starter.ApplicationContextSpec
import io.micronaut.starter.BuildBuilder
import io.micronaut.starter.build.BuildTestUtil
import io.micronaut.starter.build.BuildTestVerifier
import io.micronaut.starter.build.dependencies.Scope
import io.micronaut.starter.feature.Features
import io.micronaut.starter.options.BuildTool
import io.micronaut.starter.options.BuildToolUtils
import io.micronaut.starter.options.MicronautJdkVersionConfiguration
import io.micronaut.starter.options.TestFramework

import java.util.stream.Collectors

class TestContainersSpec extends ApplicationContextSpec {

    void "test oracle dependency is present for gradle"() {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.GRADLE)
                .features([TestContainers.NAME, 'oracle'])
                .render()

        then:
        template.contains('testImplementation("org.testcontainers:testcontainers-oracle-free")')
        template.contains('testImplementation("org.testcontainers:testcontainers")')
    }

    void "test mysql dependency is present for gradle"() {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.GRADLE)
                .features([TestContainers.NAME, 'mysql'])
                .render()

        then:
        template.contains('testImplementation("org.testcontainers:testcontainers-mysql")')
        template.contains('testImplementation("org.testcontainers:testcontainers")')
    }

    void "test postgres dependency is present for gradle"() {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.GRADLE)
                .features([TestContainers.NAME, 'postgres'])
                .render()

        then:
        template.contains('testImplementation("org.testcontainers:testcontainers-postgresql")')
        template.contains('testImplementation("org.testcontainers:testcontainers")')
    }

    void "test mariadb dependency is present for gradle"() {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.GRADLE)
                .features([TestContainers.NAME, 'mariadb'])
                .render()

        then:
        template.contains('testImplementation("org.testcontainers:testcontainers-mariadb")')
        template.contains('testImplementation("org.testcontainers:testcontainers")')
    }

    void "test sqlserver dependency is present for gradle"() {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.GRADLE)
                .features([TestContainers.NAME, 'sqlserver'])
                .render()

        then:
        template.contains('testImplementation("org.testcontainers:testcontainers-mssqlserver")')
        template.contains('testImplementation("org.testcontainers:testcontainers")')
    }

    void "test mongo-reactive dependency is present for gradle"() {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.GRADLE)
                .features([TestContainers.NAME, 'mongo-reactive'])
                .render()

        then:
        template.contains('testImplementation("org.testcontainers:testcontainers-mongodb")')
        template.contains('testImplementation("org.testcontainers:testcontainers")')
    }

    void "test mongo-sync dependency is present for gradle"() {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.GRADLE)
                .features([TestContainers.NAME, 'mongo-sync'])
                .render()

        then:
        template.contains('testImplementation("org.testcontainers:testcontainers-mongodb")')
        template.contains('testImplementation("org.testcontainers:testcontainers")')
    }

    void "test neo4j dependency is present for gradle"() {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.GRADLE)
                .features([TestContainers.NAME, Neo4jBolt.NAME])
                .render()

        then:
        template.contains('testImplementation("org.testcontainers:testcontainers-neo4j")')
        template.contains('testImplementation("org.testcontainers:testcontainers")')
    }

    void "test testcontainers core is present when no testcontainer modules are present for gradle"() {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.GRADLE)
                .features([TestContainers.NAME])
                .render()

        then:
        template.contains('testImplementation("org.testcontainers:testcontainers")')
    }

    void "testframework dependency is present for gradle for feature #feature and spock framework"() {
        when:
        def template = new BuildBuilder(beanContext, BuildTool.GRADLE)
                .features([TestContainers.NAME, feature])
                .testFramework(TestFramework.SPOCK)
                .render()

        then:
        template.contains('testImplementation("org.testcontainers:testcontainers-spock")')

        where:
        feature << ["mongo-reactive", "mongo-sync", "mysql", "postgres", "mariadb", "sqlserver", "oracle"]
    }

    void "testframework dependency is present for gradle for feature #feature and junit framework"() {

        when:
        def template = new BuildBuilder(beanContext, BuildTool.GRADLE)
                .features([TestContainers.NAME, feature])
                .testFramework(TestFramework.JUNIT)
                .render()

        then:
        template.contains('testImplementation("org.testcontainers:testcontainers-junit-jupiter")')

        where:
        feature << ["mongo-reactive", "mongo-sync", "mysql", "postgres", "mariadb", "sqlserver", "oracle"]
    }

    void "test oracle dependency is present for maven"() {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.MAVEN)
                .features([TestContainers.NAME, 'oracle'])
                .render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.MAVEN, template)

        then:
        verifier.hasDependency("org.testcontainers", "testcontainers-oracle-free", Scope.TEST)
        verifier.hasDependency("org.testcontainers", "testcontainers", Scope.TEST)
    }

    void "test mysql dependency is present for maven"() {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.MAVEN)
                .features([TestContainers.NAME, 'mysql'])
                .render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.MAVEN, template)

        then:
        verifier.hasDependency("org.testcontainers", "testcontainers-mysql", Scope.TEST)
        verifier.hasDependency("org.testcontainers", "testcontainers", Scope.TEST)
    }

    void "test postgres dependency is present for maven"() {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.MAVEN)
                .features([TestContainers.NAME, 'postgres'])
                .render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.MAVEN, template)

        then:
        verifier.hasDependency("org.testcontainers", "testcontainers-postgresql", Scope.TEST)
        verifier.hasDependency("org.testcontainers", "testcontainers", Scope.TEST)
    }

    void "test mariadb dependency is present for maven"() {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.MAVEN)
                .features([TestContainers.NAME, 'mariadb'])
                .render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.MAVEN, template)

        then:
        verifier.hasDependency("org.testcontainers", "testcontainers-mariadb", Scope.TEST)
        verifier.hasDependency("org.testcontainers", "testcontainers", Scope.TEST)
    }

    void "test sqlserver dependency is present for maven"() {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.MAVEN)
                .features([TestContainers.NAME, 'sqlserver'])
                .render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.MAVEN, template)

        then:
        verifier.hasDependency("org.testcontainers", "testcontainers-mssqlserver", Scope.TEST)
        verifier.hasDependency("org.testcontainers", "testcontainers", Scope.TEST)
    }

    void "test mongo-reactive dependency is present for maven"() {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.MAVEN)
                .features([TestContainers.NAME, 'mongo-reactive'])
                .render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.MAVEN, template)

        then:
        verifier.hasDependency("org.testcontainers", "testcontainers-mongodb", Scope.TEST)
        verifier.hasDependency("org.testcontainers", "testcontainers", Scope.TEST)
    }

    void "test mongo-sync dependency is present for maven"() {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.MAVEN)
                .features([TestContainers.NAME, 'mongo-sync'])
                .render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.MAVEN, template)

        then:
        verifier.hasDependency("org.testcontainers", "testcontainers-mongodb", Scope.TEST)
        verifier.hasDependency("org.testcontainers", "testcontainers", Scope.TEST)
    }

    void "test testcontainers dependency is present and no testcontainer modules are present for maven"() {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.MAVEN)
                .features([TestContainers.NAME])
                .render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.MAVEN, template)

        then:
        verifier.hasDependency("org.testcontainers", "testcontainers", Scope.TEST)
    }

    void "testframework dependency is present for maven for feature #feature and spock framework"() {
        when:
        def template = new BuildBuilder(beanContext, BuildTool.MAVEN)
                .features([TestContainers.NAME, feature])
                .testFramework(TestFramework.SPOCK)
                .render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.MAVEN, template)

        then:
        verifier.hasDependency("org.testcontainers", "testcontainers-spock", Scope.TEST)

        where:
        feature << ["mongo-reactive", "mongo-sync", "mysql", "postgres", "mariadb", "sqlserver", "oracle"]
    }

    void "testframework dependency is present for maven for feature #feature and junit framework"() {

        when:
        def template = new BuildBuilder(beanContext, BuildTool.MAVEN)
                .features([TestContainers.NAME, feature])
                .testFramework(TestFramework.JUNIT)
                .render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.MAVEN, template)

        then:
        verifier.hasDependency("org.testcontainers", "testcontainers-junit-jupiter", Scope.TEST)

        where:
        feature << ["mongo-reactive", "mongo-sync", "mysql", "postgres", "mariadb", "sqlserver", "oracle"]
    }

    void "test there is a dependency for every non embedded driver feature"() {
        when:
        String mavenTemplate = new BuildBuilder(beanContext, BuildTool.MAVEN)
                .jdkVersion(MicronautJdkVersionConfiguration.DEFAULT_OPTION)
                .features([TestContainers.NAME, driverFeature.getName()])
                .render()

        String gradleTemplate = new BuildBuilder(beanContext, BuildTool.GRADLE)
                .jdkVersion(MicronautJdkVersionConfiguration.DEFAULT_OPTION)
                .features([TestContainers.NAME, driverFeature.getName()])
                .render()

        then:
        gradleTemplate.contains("org.testcontainers")
        mavenTemplate.contains("org.testcontainers")

        where:
        driverFeature <<  beanContext.streamOfType(DatabaseDriverFeature)
                .filter({ f ->  !f.embedded() })
                .collect(Collectors.toList())
    }

    void "test all non embedded drivers apply the test containers feature for Maven"() {
        when:
        Features features = getFeatures([TestContainers.NAME, driverFeature.getName()],
                null,
                null,
                BuildTool.MAVEN)

        then:
        features.contains("testcontainers")

        where:
        driverFeature <<  beanContext.streamOfType(DatabaseDriverFeature)
                .filter(f -> f.name != "oracle-cloud-atp")
                .filter({ f ->  !f.embedded() })
                .collect(Collectors.toList())
    }

    void "test cassandra dependency is present for #buildTool"(BuildTool buildTool) {
        when:
        String template = new BuildBuilder(beanContext, buildTool)
                .features([TestContainers.NAME, Cassandra.NAME])
                .render()

        BuildTestVerifier verifier = BuildTestUtil.verifier(buildTool, template)

        then:
        verifier.hasDependency("org.testcontainers", "testcontainers-cassandra", Scope.TEST)

        where:
        buildTool << BuildToolUtils.JVM_BUILD_TOOLS
    }
}
