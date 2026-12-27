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
package io.micronaut.starter.feature.build.mill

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

class MillSpec extends ApplicationContextSpec implements CommandOutputFixture {

    void 'a #language application with Mill has the files of the build tool'(Language language) {
        when:
        Map<String, String> project = generate(ApplicationType.DEFAULT, new Options(language, language.defaults.test, BuildTool.MILL))

        then:
        project.keySet().containsAll(["mill", "mill.bat", "build.mill"])
        project["build.mill"].startsWith("//| mill-version: $Mill.MILL_VERSION\n")

        and: 'no file of another build tool'
        project.keySet().every { !it.contains("gradle") && !it.contains("mvn") && !it.contains("sbt") }

        where:
        language << [Language.JAVA, Language.KOTLIN, Language.GROOVY, Language.SCALA]
    }

    void 'the #script script falls back to the Mill version of the build'(String script) {
        expect:
        getClass().getResource("/mill/$script").text.contains(Mill.MILL_VERSION)

        where:
        script << ["mill", "mill.bat"]
    }

    void 'the build of a #language application runs the annotation processors with #module'(Language language, String module, String processors, String compilerModule) {
        when:
        String build = new BuildBuilder(beanContext, BuildTool.MILL).language(language).render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.MILL, language, build)

        then:
        verifier.hasBom("io.micronaut.platform", "micronaut-platform", Scope.COMPILE)
        verifier.hasDependency("io.micronaut.serde", "micronaut-serde-processor", processors)
        verifier.hasDependency("io.micronaut", "micronaut-http-server-netty", Scope.COMPILE)
        verifier.hasDependency("io.micronaut", "micronaut-http-client", Scope.TEST)
        build.contains("trait MicronautModule extends $module")
        build.contains(compilerModule)

        where:
        language        | module              | processors                   | compilerModule
        Language.JAVA   | "MavenModule"       | "annotationProcessorsMvnDeps" | "io.micronaut:micronaut-inject-java"
        Language.KOTLIN | "KotlinMavenModule" | "kotlinSymbolProcessors"     | "io.micronaut:micronaut-inject-kotlin"
        Language.GROOVY | "GroovyMavenModule" | "compileMvnDeps"             | "io.micronaut:micronaut-inject-groovy"
        Language.SCALA  | "SbtModule"         | "annotationProcessorsMvnDeps" | "io.micronaut.scala:micronaut-inject-scala_"
    }

    void 'the #feature feature needs a Micronaut plugin, which Mill lacks'(String feature) {
        when:
        generate(ApplicationType.DEFAULT, new Options(Language.JAVA, TestFramework.JUNIT, BuildTool.MILL), [feature])

        then:
        IllegalArgumentException e = thrown()
        e.message.contains("Feature $feature does not support build tool mill.")

        where:
        feature << ["graalvm", "test-resources", "micronaut-aot", "crac", "jib"]
    }

    void 'the test framework #testFramework with Mill is only for #language'(TestFramework testFramework, Language language, Language other) {
        when:
        generate(ApplicationType.DEFAULT, new Options(language, testFramework, BuildTool.MILL))

        then:
        noExceptionThrown()

        when:
        generate(ApplicationType.DEFAULT, new Options(other, testFramework, BuildTool.MILL))

        then:
        IllegalArgumentException e = thrown()
        e.message.contains("With the mill build tool you can only use $testFramework testing framework with $language.")

        where:
        testFramework        | language        | other
        TestFramework.SPOCK  | Language.GROOVY | Language.JAVA
        TestFramework.KOTEST | Language.KOTLIN | Language.JAVA
    }

    void 'a feature that requires kapt is rejected, because Mill has no kapt'() {
        when:
        generate(ApplicationType.CLI, new Options(Language.KOTLIN, TestFramework.JUNIT, BuildTool.MILL))

        then:
        IllegalArgumentException e = thrown()
        e.message == "Feature picocli-kotlin-application requires Kapt, which the mill build tool does not support."
    }
}
