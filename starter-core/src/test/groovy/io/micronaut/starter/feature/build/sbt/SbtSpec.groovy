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
package io.micronaut.starter.feature.build.sbt

import io.micronaut.starter.ApplicationContextSpec
import io.micronaut.starter.BuildBuilder
import io.micronaut.starter.application.ApplicationType
import io.micronaut.starter.build.BuildTestUtil
import io.micronaut.starter.build.BuildTestVerifier
import io.micronaut.starter.build.dependencies.Dependency
import io.micronaut.starter.build.dependencies.Scope
import io.micronaut.starter.build.sbt.SbtConfiguration
import io.micronaut.starter.build.sbt.SbtDependency
import io.micronaut.starter.fixture.CommandOutputFixture
import io.micronaut.starter.options.BuildTool
import io.micronaut.starter.options.Language
import io.micronaut.starter.options.Options
import io.micronaut.starter.options.TestFramework

class SbtSpec extends ApplicationContextSpec implements CommandOutputFixture {

    void 'an sbt application has the files of the build tool'() {
        when:
        Map<String, String> project = generate(ApplicationType.DEFAULT, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT))

        then:
        project.keySet().containsAll(["sbt", "build.sbt", "project/build.properties", "project/plugins.sbt"])
        project["project/build.properties"] == "sbt.version=$Sbt.SBT_VERSION\n"
        project["project/plugins.sbt"].contains('addSbtPlugin("com.eed3si9n" % "sbt-assembly" % ')
        project["project/plugins.sbt"].contains('addSbtPlugin("com.github.sbt.junit" % "sbt-jupiter-interface" % ')
        project[".gitignore"].contains(".bsp/")

        and: 'no file of another build tool'
        project.keySet().every { !it.contains("gradle") && !it.contains("mvn") && !it.contains("mill") }
    }

    void 'the script runs the sbt version of the build'() {
        expect:
        getClass().getResource("/sbt/sbt").text.contains(Sbt.SBT_VERSION)
    }

    void 'the build runs the Micronaut compiler plugin with the annotation processors'() {
        when:
        String build = new BuildBuilder(beanContext, BuildTool.SBT).render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.SBT, Language.SCALA, build)

        then:
        verifier.hasBom("io.micronaut.platform", "micronaut-platform", Scope.COMPILE)
        verifier.hasAnnotationProcessor("io.micronaut.serde", "micronaut-serde-processor")
        verifier.hasDependency("io.micronaut", "micronaut-http-server-netty", Scope.COMPILE)
        verifier.hasDependency("io.micronaut.scala", "micronaut-runtime-scala", Scope.RUNTIME)
        verifier.hasDependency("io.micronaut.test", "micronaut-test-junit5", Scope.TEST)
        build.contains('addCompilerPlugin(("io.micronaut.scala" % "micronaut-inject-scala" % micronautScalaVersion).cross(CrossVersion.full))')
        build.contains('Compile / managedClasspath ++= Classpaths.managedJars(AnnotationProcessor, ')
        build.contains('Compile / mainClass := Some("example.micronaut.Application")')
        build.contains('assembly / assemblyJarName := s"${name.value}-${version.value}-all.jar"')
    }

    void 'a dependency with the scope #scope is in the configuration #configuration'(Scope scope, SbtConfiguration configuration) {
        expect:
        SbtConfiguration.of(scope).get() == configuration

        where:
        scope                          || configuration
        Scope.ANNOTATION_PROCESSOR     || SbtConfiguration.ANNOTATION_PROCESSOR
        Scope.API                      || SbtConfiguration.COMPILE
        Scope.COMPILE                  || SbtConfiguration.COMPILE
        Scope.COMPILE_ONLY             || SbtConfiguration.PROVIDED
        Scope.RUNTIME                  || SbtConfiguration.RUNTIME
        Scope.SCALA_COMPILER_PLUGIN    || SbtConfiguration.COMPILER_PLUGIN
        Scope.TEST                     || SbtConfiguration.TEST
        Scope.TEST_COMPILE_ONLY        || SbtConfiguration.TEST
        Scope.TEST_RUNTIME             || SbtConfiguration.TEST
        Scope.TEST_ANNOTATION_PROCESSOR || SbtConfiguration.ANNOTATION_PROCESSOR
    }

    void 'a module with the scopes #scopes is listed once, in the configuration #configuration'(List<Scope> scopes, SbtConfiguration configuration) {
        given:
        def context = buildGeneratorContext([], { c -> }, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT))
        scopes.each { context.addDependency(Dependency.builder().groupId("com.example").artifactId("library").version("1.0").scope(it)) }

        when:
        List<SbtDependency> dependencies = SbtDependency.listOf(context).findAll { it.artifactId == "library" }

        then:
        dependencies*.configuration == [configuration]

        where:
        scopes                           || configuration
        [Scope.COMPILE, Scope.TEST]      || SbtConfiguration.COMPILE
        [Scope.COMPILE_ONLY, Scope.TEST] || SbtConfiguration.PROVIDED
        [Scope.RUNTIME, Scope.TEST]      || SbtConfiguration.RUNTIME
    }

    void 'the #feature feature needs a Micronaut plugin, which sbt lacks'(String feature) {
        when:
        generate(ApplicationType.DEFAULT, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT), [feature])

        then:
        IllegalArgumentException e = thrown()
        e.message.contains("Feature $feature does not support build tool sbt.")

        where:
        feature << ["graalvm", "test-resources", "micronaut-aot", "crac", "jib"]
    }

    void 'a gRPC application needs a protobuf plugin, which the sbt build lacks'() {
        when:
        generate(ApplicationType.GRPC, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT))

        then:
        IllegalArgumentException e = thrown()
        e.message == "Application type grpc does not support build tool sbt."
    }

    void 'sbt does not support #language'(Language language) {
        when:
        generate(ApplicationType.DEFAULT, new Options(language, language.defaults.test, BuildTool.SBT))

        then:
        IllegalArgumentException e = thrown()
        e.message.contains("You can only use sbt build tool with scala.")

        where:
        language << [Language.JAVA, Language.KOTLIN, Language.GROOVY]
    }

    void 'the results of the forked tests survive an interrupted thread that logs'() {
        when:
        String build = new BuildBuilder(beanContext, BuildTool.SBT).render()

        then: 'see https://github.com/sbt/sbt/issues/10225'
        build.contains('Test / fork := true')
        build.contains('Test / testPersistentWorker := true')
    }
}
