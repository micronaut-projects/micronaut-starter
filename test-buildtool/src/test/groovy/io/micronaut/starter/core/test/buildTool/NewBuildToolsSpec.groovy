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
package io.micronaut.starter.core.test.buildTool

import io.micronaut.starter.application.ApplicationType
import io.micronaut.starter.application.generator.GeneratorContext
import io.micronaut.starter.build.dependencies.CoordinateResolver
import io.micronaut.starter.build.dependencies.Dependency
import io.micronaut.starter.feature.Feature
import io.micronaut.starter.options.BuildTool
import io.micronaut.starter.options.Language
import io.micronaut.starter.test.CommandSpec
import spock.lang.Retry

import java.util.zip.ZipFile

/**
 * Generates applications for Scala, sbt and Mill, then builds them and runs their tests.
 */
@Retry // sometimes CI gets connection failure/reset resolving dependencies from Maven central
class NewBuildToolsSpec extends CommandSpec {

    private static final List<BuildTool> SCALA_BUILD_TOOLS = [BuildTool.GRADLE_KOTLIN, BuildTool.GRADLE, BuildTool.SBT, BuildTool.MILL]

    private static final Map<Language, String> GREETER_TESTS = [
            (Language.SCALA) : '''\
package example.micronaut

import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.stereotype.Component

import scala.compiletime.uninitialized

@Component
class Greeter:
  def greet: String = "Hello"

@MicronautTest
class GreeterTest:

  @Inject
  var greeter: Greeter = uninitialized

  @Test
  def testGreeter(): Unit =
    assertEquals("Hello", greeter.greet)
''',
            (Language.JAVA)  : '''\
package example.micronaut;

import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Component;

import static org.junit.jupiter.api.Assertions.assertEquals;

@MicronautTest
class GreeterTest {

    @Inject
    Greeter greeter;

    @Test
    void testGreeter() {
        assertEquals("Hello", greeter.greet());
    }

    @Component
    static class Greeter {
        String greet() {
            return "Hello";
        }
    }
}
''',
            (Language.KOTLIN): '''\
package example.micronaut

import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.stereotype.Component

@Component
class Greeter {
    fun greet() = "Hello"
}

@MicronautTest
class GreeterTest {

    @Inject
    lateinit var greeter: Greeter

    @Test
    fun testGreeter() {
        assertEquals("Hello", greeter.greet())
    }
}
''']

    void setupSpec() {
        beanContext.registerSingleton(Feature, new SpringAnnotationsInTests())
    }

    @Override
    String getTempDirectoryPrefix() {
        "test-newbuildtools"
    }

    void 'a #lang application with #buildTool builds and its tests pass'(Language lang, BuildTool buildTool) {
        given:
        generateProject(lang, buildTool)

        when:
        String output = executeBuild(buildTool, testAndPackage(buildTool))

        then:
        buildSucceeded(buildTool, output)
        packaged(buildTool)

        where:
        [lang, buildTool] << SCALA_BUILD_TOOLS.collect { [Language.SCALA, it] } +
                [Language.JAVA, Language.KOTLIN, Language.GROOVY].collect { [it, BuildTool.MILL] }
    }

    void 'a Scala #applicationType application with #buildTool builds and its tests pass'(ApplicationType applicationType, BuildTool buildTool) {
        given:
        generateProject(Language.SCALA, buildTool, [], applicationType)

        when:
        String output = executeBuild(buildTool, testAndPackage(buildTool))

        then:
        buildSucceeded(buildTool, output)
        packaged(buildTool)

        where:
        [applicationType, buildTool] << [[ApplicationType.CLI, ApplicationType.FUNCTION, ApplicationType.MESSAGING], SCALA_BUILD_TOOLS - BuildTool.GRADLE].combinations()
    }

    void 'the annotation processors of the features run for #lang with #buildTool'(Language lang, BuildTool buildTool) {
        given:
        generateProject(lang, buildTool, ["data-jdbc", "h2", "openapi", "validation", "security-jwt", "management"])

        when:
        String output = executeBuild(buildTool, testAndPackage(buildTool))

        then:
        buildSucceeded(buildTool, output)
        packaged(buildTool)

        where:
        [lang, buildTool] << SCALA_BUILD_TOOLS.collect { [Language.SCALA, it] } +
                [Language.JAVA, Language.KOTLIN, Language.GROOVY].collect { [it, BuildTool.MILL] }
    }

    void 'an annotation processor that only the tests have runs for #lang with #buildTool'(Language lang, BuildTool buildTool) {
        given: 'a bean of the tests, which needs the processor for the Spring annotations'
        generateProject(lang, buildTool, [SpringAnnotationsInTests.NAME])
        new File(dir, lang.getTestSourcePath("/example/micronaut/GreeterTest")).text = GREETER_TESTS[lang]

        when:
        String output = executeBuild(buildTool, "test")

        then:
        buildSucceeded(buildTool, output)

        where:
        [lang, buildTool] << SCALA_BUILD_TOOLS.collect { [Language.SCALA, it] } +
                [Language.JAVA, Language.KOTLIN].collect { [it, BuildTool.MILL] }
    }

    void 'sbt starts the database that the tests need, and optimizes the packaged application'() {
        given:
        generateProject(Language.SCALA, BuildTool.SBT, ["data-jdbc", "postgres", "flyway", "micronaut-aot"])

        when:
        String output = executeBuild(BuildTool.SBT, testAndPackage(BuildTool.SBT))

        then:
        buildSucceeded(BuildTool.SBT, output)
        output.contains("[test-resources]")
        packaged(BuildTool.SBT)

        and: 'the JAR has the classes of Micronaut AOT'
        new ZipFile(sbtArchive()).withCloseable { jar ->
            jar.stream().anyMatch { it.name.startsWith("io/micronaut/aot/generated/") }
        }
    }

    private static String testAndPackage(BuildTool buildTool) {
        switch (buildTool) {
            case BuildTool.SBT:
                return "test assembly"
            case BuildTool.MILL:
                return "test + assembly"
            default:
                return "build"
        }
    }

    private boolean packaged(BuildTool buildTool) {
        switch (buildTool) {
            case BuildTool.SBT:
                return sbtArchive().exists()
            case BuildTool.MILL:
                return new File(dir, "out/assembly.dest/out.jar").exists()
            default:
                return new File(dir, "build/libs/foo-0.1-all.jar").exists()
        }
    }

    private File sbtArchive() {
        String scalaVersion = beanContext.getBean(CoordinateResolver).resolve("scala3-library_3").get().version
        new File(dir, "target/out/jvm/scala-$scalaVersion/foo/foo-0.1-all.jar")
    }

    /**
     * Adds a processor and the annotations that it reads to the tests, but not to the application.
     */
    private static class SpringAnnotationsInTests implements Feature {
        static final String NAME = "spring-annotations-in-tests"

        @Override
        String getName() {
            NAME
        }

        @Override
        boolean supports(ApplicationType applicationType) {
            true
        }

        @Override
        void apply(GeneratorContext generatorContext) {
            generatorContext.addDependency(Dependency.builder().groupId("io.micronaut.spring").artifactId("micronaut-spring-annotation").testAnnotationProcessor())
            generatorContext.addDependency(Dependency.builder().groupId("org.springframework").artifactId("spring-context").test())
        }
    }
}
