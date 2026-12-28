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
package io.micronaut.starter.feature.lang.scala

import io.micronaut.starter.ApplicationContextSpec
import io.micronaut.starter.BuildBuilder
import io.micronaut.starter.application.ApplicationType
import io.micronaut.starter.build.BuildTestUtil
import io.micronaut.starter.build.BuildTestVerifier
import io.micronaut.starter.build.dependencies.Scope
import io.micronaut.starter.fixture.CommandOutputFixture
import io.micronaut.starter.options.BuildTool
import io.micronaut.starter.options.Language
import io.micronaut.starter.options.Options
import io.micronaut.starter.options.TestFramework

class ScalaSpec extends ApplicationContextSpec implements CommandOutputFixture {

    void 'a Scala application with #buildTool has an application class and a test'(BuildTool buildTool) {
        when:
        Map<String, String> project = generate(ApplicationType.DEFAULT, new Options(Language.SCALA, TestFramework.JUNIT, buildTool))

        then:
        project["src/main/scala/example/micronaut/Application.scala"].contains("object Application:")
        project["src/test/scala/example/micronaut/FooTest.scala"].contains("class FooTest:")
        project["micronaut-cli.yml"].contains("sourceLanguage: scala")
        project["README.md"].contains("https://micronaut-projects.github.io/micronaut-scala/latest/guide/")

        where:
        buildTool << [BuildTool.GRADLE_KOTLIN, BuildTool.GRADLE, BuildTool.SBT, BuildTool.MILL]
    }

    void 'the #buildTool build runs the Micronaut compiler plugin for its Scala version'(BuildTool buildTool, String classpath) {
        when:
        String build = new BuildBuilder(beanContext, buildTool).language(Language.SCALA).render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(buildTool, Language.SCALA, build)
        def library = build =~ /org\.scala-lang:scala3-library_3:([\d.]+)/
        def plugin = build =~ /scalaCompilerPlugins\("io\.micronaut\.scala:micronaut-inject-scala_([\d.]+):/

        then:
        build.contains('id("scala")')
        library.find() && plugin.find() && library.group(1) == plugin.group(1)
        verifier.hasAnnotationProcessor("io.micronaut.serde", "micronaut-serde-processor")
        verifier.hasDependency("io.micronaut.scala", "micronaut-runtime-scala", Scope.RUNTIME)
        build.contains(classpath)

        where:
        buildTool               || classpath
        BuildTool.GRADLE_KOTLIN || "classpath += options.annotationProcessorPath!!\n"
        BuildTool.GRADLE        || "classpath += options.annotationProcessorPath\n"
    }

    void 'a native image initializes the Scala library at build time with #buildTool'(BuildTool buildTool, String file) {
        when:
        Map<String, String> scala = generate(ApplicationType.DEFAULT, new Options(Language.SCALA, TestFramework.JUNIT, buildTool), ['graalvm'])
        Map<String, String> java = generate(ApplicationType.DEFAULT, new Options(Language.JAVA, TestFramework.JUNIT, buildTool), ['graalvm'])

        then:
        scala[file].contains('buildArgs.add("--initialize-at-build-time=io.micronaut.scala,scala")')
        !java[file].contains('--initialize-at-build-time')

        where:
        buildTool               || file
        BuildTool.GRADLE_KOTLIN || 'build.gradle.kts'
        BuildTool.GRADLE        || 'build.gradle'
    }

    void 'the scala feature is not for an application in #language'(Language language) {
        when:
        generate(ApplicationType.DEFAULT, new Options(language, language.defaults.test, BuildTool.GRADLE), ['scala'])

        then:
        IllegalArgumentException e = thrown()
        e.message.contains("Feature scala does not support language $language.")

        where:
        language << [Language.JAVA, Language.KOTLIN, Language.GROOVY]
    }

    void 'Gradle, sbt and Mill are the build tools for Scala'() {
        when:
        generate(ApplicationType.DEFAULT, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.MAVEN))

        then:
        IllegalArgumentException e = thrown()
        e.message.contains("scala applications must use the gradle, gradle_kotlin, sbt or mill build tool.")
    }

    void 'JUnit is the test framework for Scala, not #testFramework'(TestFramework testFramework) {
        when:
        generate(ApplicationType.DEFAULT, new Options(Language.SCALA, testFramework, BuildTool.GRADLE))

        then:
        IllegalArgumentException e = thrown()
        e.message.contains("scala applications must use the junit test framework.")

        where:
        testFramework << [TestFramework.SPOCK, TestFramework.KOTEST]
    }

    void 'the #feature feature has no template for Scala'(String feature) {
        when:
        generate(ApplicationType.DEFAULT, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.GRADLE), [feature])

        then:
        IllegalArgumentException e = thrown()
        e.message.contains("Feature $feature does not support language scala.")

        where:
        feature << ["google-cloud-function", "azure-function", "oracle-function", "dynamodb", "kafka-streams"]
    }

    void 'the example controller of #feature is written in Scala'(String feature) {
        when:
        Map<String, String> project = generate(ApplicationType.DEFAULT, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT), [feature])

        then:
        project.any { it.key.endsWith("Controller.scala") && it.value.contains("Controller:\n") }

        where:
        feature << ["swagger-ui", "aws-lambda"]
    }
}
