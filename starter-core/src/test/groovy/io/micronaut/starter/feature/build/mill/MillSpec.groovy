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
import io.micronaut.starter.application.generator.GeneratorContext
import io.micronaut.starter.build.BuildTestUtil
import io.micronaut.starter.build.BuildTestVerifier
import io.micronaut.starter.build.dependencies.Dependency
import io.micronaut.starter.build.dependencies.Phase
import io.micronaut.starter.build.dependencies.Scope
import io.micronaut.starter.build.dependencies.Source
import io.micronaut.starter.build.mill.MillBuild
import io.micronaut.starter.build.mill.MillBuildCreator
import io.micronaut.starter.build.mill.MillDependencies
import io.micronaut.starter.build.mill.MillDependency
import io.micronaut.starter.build.mill.MillTask
import io.micronaut.starter.feature.lang.scala.Scala
import io.micronaut.starter.fixture.CommandOutputFixture
import io.micronaut.starter.options.BuildTool
import io.micronaut.starter.options.JdkVersion
import io.micronaut.starter.options.Language
import io.micronaut.starter.options.Options
import io.micronaut.starter.options.TestFramework
import io.micronaut.starter.rocker.feature.build.mill.templates.buildMill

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

    void 'a Kotlin application only sees the API of the JDK that it is for'() {
        when:
        String build = build(buildGeneratorContext([], { c -> }, new Options(Language.KOTLIN, TestFramework.JUNIT, BuildTool.MILL, JdkVersion.JDK_21)))

        then:
        build.contains('"-Xjdk-release=21"')
        build.contains('def kspJvmTarget = "21"')
    }

    void 'a bill of materials that only the tests have does not manage the application'() {
        given:
        GeneratorContext context = buildGeneratorContext([], { c -> }, new Options(Language.JAVA, TestFramework.JUNIT, BuildTool.MILL))
        [["application-bom", Scope.COMPILE], ["shared-bom", Scope.COMPILE], ["shared-bom", Scope.TEST], ["tests-bom", Scope.TEST]].each { name, scope ->
            context.addDependency(Dependency.builder().groupId("com.example").artifactId(name).version("1.0").pom().scope(scope as Scope))
        }

        when:
        String build = build(context)

        then:
        build.contains('\n  def bomMvnDeps = super.bomMvnDeps() ++ Seq(\n    mvn"com.example:application-bom:1.0",\n    mvn"com.example:shared-bom:1.0"\n  )\n')
        build.contains('\n    def bomMvnDeps = super.bomMvnDeps() ++ Seq(\n      mvn"com.example:tests-bom:1.0"\n    )\n')
        build.count("tests-bom") == 1
        build.count("shared-bom") == 1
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

    void 'the tests start one database for #features'(List<String> features, List<String> urls) {
        when:
        Map<String, String> project = generate(ApplicationType.DEFAULT, new Options(Language.JAVA, TestFramework.JUNIT, BuildTool.MILL), features)
        String testConfiguration = project["src/test/resources/application-test.properties"] ?: ""

        then: 'the build has the container'
        project["build.mill"].contains("org.testcontainers:testcontainers-postgresql")
        !project["build.mill"].contains("test-resources")

        and: 'a URL starts it, if that is the only one'
        testConfiguration.readLines().findAll { it.contains("url=") } == urls

        where:
        features                                             || urls
        ["data-jdbc", "postgres", "flyway"]                  || ["datasources.default.url=jdbc\\:tc\\:postgresql\\:14\\:///postgres"]
        ["data-r2dbc", "postgres"]                           || ["r2dbc.datasources.default.url=r2dbc\\:tc\\:postgresql\\:///db?TC_IMAGE_TAG\\=12"]
        ["data-r2dbc", "postgres", "flyway"]                 || []
        ["data-hibernate-reactive", "postgres"]              || []
        ["data-hibernate-reactive", "postgres", "liquibase"] || []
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

    void 'the tests of a #language application run the processors of the application and their own'(Language language, String own) {
        given:
        GeneratorContext context = buildGeneratorContext([], { c -> }, new Options(language, language.defaults.test, BuildTool.MILL))
        context.addDependency(Dependency.builder().groupId("com.example").artifactId("shared").version("1.0").annotationProcessor())
        context.addDependency(Dependency.builder().groupId("com.example").artifactId("shared").version("1.0").testAnnotationProcessor())
        context.addDependency(Dependency.builder().groupId("com.example").artifactId("only-tests").version("1.0").testAnnotationProcessor())

        when:
        String build = build(context)
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.MILL, language, build)

        then:
        verifier.hasAnnotationProcessor("com.example", "shared")
        verifier.hasTestAnnotationProcessor("com.example", "shared")
        verifier.hasTestAnnotationProcessor("com.example", "only-tests")
        !verifier.hasAnnotationProcessor("com.example", "only-tests")
        build.contains(own)

        where:
        language        | own
        Language.JAVA   | 'def annotationProcessorsMvnDeps = super.annotationProcessorsMvnDeps() ++ Seq(\n      mvn"com.example:only-tests:1.0"\n    )'
        Language.KOTLIN | 'def kotlinSymbolProcessors = super.kotlinSymbolProcessors() ++ Seq(\n      mvn"com.example:only-tests:1.0"\n    )'
        Language.SCALA  | 'def annotationProcessorsMvnDeps = super.annotationProcessorsMvnDeps() ++ Seq(\n      mvn"com.example:only-tests:1.0"\n    )'
        Language.GROOVY | 'def compileMvnDeps = Seq(\n      mvn"com.example:only-tests:1.0",\n      mvn"com.example:shared:1.0"'
    }

    void 'the build adds the compiler plugin #artifactId of a feature'(String artifactId, String expected) {
        given:
        GeneratorContext context = buildGeneratorContext([], { c -> }, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.MILL))
        String id = artifactId.replace("SCALA_VERSION", Scala.scalaVersion(context))

        expect: 'the Micronaut module adds the one of Micronaut'
        build(context).count("scalacPluginMvnDeps") == 1

        when:
        context.addDependency(Dependency.builder().groupId("com.example").artifactId(id).version("1.0").scope(Scope.SCALA_COMPILER_PLUGIN))

        then:
        build(context).contains("  def scalacPluginMvnDeps = super.scalacPluginMvnDeps() ++ Seq(\n    $expected\n  )\n")

        where:
        artifactId             || expected
        "plugin_SCALA_VERSION" || 'mvn"com.example:plugin_${scalaVersion()}:1.0"'
        "plugin_3"             || 'mvn"com.example:plugin_3:1.0"'
    }

    void 'a compiler plugin that only the tests have follows the version of Scala'() {
        given:
        GeneratorContext context = buildGeneratorContext([], { c -> }, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.MILL))
        Scope tests = new Scope(Source.TEST, [Phase.SCALA_COMPILER_PLUGIN], 16)

        when: 'the tests also have a plugin of the application and the one of Micronaut'
        [["only-tests", tests], ["shared", tests], ["shared", Scope.SCALA_COMPILER_PLUGIN]].each { name, scope ->
            context.addDependency(Dependency.builder()
                    .groupId("com.example")
                    .artifactId(name + "_" + Scala.scalaVersion(context))
                    .version("1.0")
                    .scope(scope as Scope))
        }
        context.addDependency(Dependency.builder().lookupArtifactId(Scala.compilerPlugin(context).artifactId).scope(tests))
        String build = build(context)

        then:
        build.contains('\n  def scalacPluginMvnDeps = super.scalacPluginMvnDeps() ++ Seq(\n    mvn"com.example:shared_${scalaVersion()}:1.0"\n  )\n')
        build.contains('\n    def scalacPluginMvnDeps = super.scalacPluginMvnDeps() ++ Seq(\n      mvn"com.example:only-tests_${this.scalaVersion()}:1.0"\n    )\n')
        build.count("com.example:shared_") == 1
        build.count("micronaut-inject-scala_") == 1
    }

    void 'the tests cannot have another version of a #kind of the application'(String kind, Scope main, Scope test) {
        given:
        GeneratorContext context = buildGeneratorContext([], { c -> }, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.MILL))
        Closure<Dependency.Builder> shared = { String version, Scope scope ->
            Dependency.builder().groupId("com.example").artifactId("shared_3").version(version).scope(scope)
        }

        when: 'the tests ask for the same version, or for none'
        context.addDependency(shared("1.0", main))
        context.addDependency(shared("1.0", test))
        context.addDependency(shared(null, test))

        then:
        build(context).count("com.example:shared_3:1.0") == 1

        when:
        context.addDependency(shared("2.0", test))
        build(context)

        then:
        IllegalArgumentException e = thrown()
        e.message == "The features need com.example:shared_3 with the version 2.0 and with the version 1.0, but the build can only have one of them"

        where:
        kind                   | main                        | test
        "compiler plugin"      | Scope.SCALA_COMPILER_PLUGIN | new Scope(Source.TEST, [Phase.SCALA_COMPILER_PLUGIN], 16)
        "annotation processor" | Scope.ANNOTATION_PROCESSOR  | Scope.TEST_ANNOTATION_PROCESSOR
    }

    void 'the order of two dependencies on a module does not matter for the scope #scope.phases'(Scope scope) {
        given:
        GeneratorContext context = buildGeneratorContext([], { c -> }, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.MILL))
        List<Dependency> others = context.dependencies.toList()
        Closure<String> buildWith = { List<Dependency.Builder> dependencies ->
            GeneratorContext ordered = Spy(context)
            ordered.getDependencies() >> others + dependencies*.build()
            build(ordered)
        }
        Closure<Dependency.Builder> shared = { String version ->
            Dependency.builder().groupId("com.example").artifactId("shared_3").version(version).scope(scope)
        }
        Closure<Dependency> module = { String artifactId -> Dependency.builder().groupId("com.example").artifactId(artifactId).build() }
        Dependency a = module("a")
        Dependency b = module("b")

        expect: 'the version of the only one that asks for one'
        [[shared(null), shared("1.0")], [shared("1.0"), shared(null)]].every {
            buildWith(it).count('mvn"com.example:shared_3') == 1 && buildWith(it).contains('mvn"com.example:shared_3:1.0"')
        }

        and: 'nothing excluded that one of them needs'
        [[shared("1.0").exclude(a), shared("1.0")], [shared("1.0"), shared("1.0").exclude(a)],
         [shared("1.0").exclude(a), shared("1.0").exclude(b)], [shared("1.0").exclude(b), shared("1.0").exclude(a)]].every {
            buildWith(it).count('mvn"com.example:shared_3') == 1 && !buildWith(it).contains("exclude(")
        }

        and: 'what both of them exclude, also if only one has a version'
        [[shared(null).exclude(a).exclude(b), shared("1.0").exclude(b)], [shared("1.0").exclude(b), shared(null).exclude(a).exclude(b)]].every {
            buildWith(it).count('mvn"com.example:shared_3') == 1 && buildWith(it).contains('mvn"com.example:shared_3:1.0".exclude("com.example" -> "b")')
        }

        and: 'the same message for two versions'
        [[shared("2.0"), shared("1.0")], [shared("1.0"), shared("2.0")]].every {
            try {
                buildWith(it)
                false
            } catch (IllegalArgumentException e) {
                e.message == "The features need com.example:shared_3 with the version 2.0 and with the version 1.0, but the build can only have one of them"
            }
        }

        where:
        scope << [Scope.ANNOTATION_PROCESSOR, Scope.SCALA_COMPILER_PLUGIN, Scope.TEST_ANNOTATION_PROCESSOR, Scope.COMPILE]
    }

    void 'a module has every phase that a feature needs for #first.source #first.phases and #second.source #second.phases with #language'(Language language, Scope first, Scope second, Map<MillTask, String> application, Map<MillTask, String> tests) {
        given:
        GeneratorContext context = buildGeneratorContext([], { c -> }, new Options(language, language.defaults.test, BuildTool.MILL))
        List<Dependency> others = context.dependencies.toList()
        Closure<Dependency> shared = { Scope scope, String version ->
            Dependency.builder().groupId("com.example").artifactId("shared").version(version).scope(scope).build()
        }
        Closure withDependencies = { List<Dependency> dependencies ->
            GeneratorContext ordered = Spy(context)
            ordered.getDependencies() >> others + dependencies
            ordered
        }
        Closure<Map<MillTask, String>> listed = { List<MillDependencies> dependencies ->
            dependencies.collectEntries { task -> [task.task(), task.dependencies().findAll { it.artifactId == "shared" }*.version.join(",")] }.findAll { it.value }
        }
        // The case that only the tests ask for a version is in a test of its own
        List<List<String>> versions = [["1.0", null], ["1.0", "1.0"]] + (first.source == second.source ? [[null, "1.0"]] : [])

        expect: 'the same for each order and also if only one of them has a version'
        versions.every { firstVersion, secondVersion ->
            List<Dependency> both = [shared(first, firstVersion), shared(second, secondVersion)]
            [both, both.reverse()].every { dependencies ->
                MillBuild build = beanContext.getBean(MillBuildCreator).create(withDependencies(dependencies), [])
                assert listed(build.dependencies()) == application
                assert listed(build.testDependencies()) == tests
                true
            }
        }

        where:
        language        | first                      | second                          | application                                    | tests
        Language.SCALA  | Scope.COMPILE_ONLY         | Scope.RUNTIME                   | [(MillTask.DEPENDENCIES): "1.0"]               | [:]
        Language.SCALA  | Scope.COMPILE_ONLY         | Scope.COMPILE                   | [(MillTask.DEPENDENCIES): "1.0"]               | [:]
        Language.SCALA  | Scope.COMPILE_ONLY         | Scope.API                       | [(MillTask.DEPENDENCIES): "1.0"]               | [:]
        Language.SCALA  | Scope.RUNTIME              | Scope.COMPILE                   | [(MillTask.DEPENDENCIES): "1.0"]               | [:]
        Language.SCALA  | Scope.COMPILE_ONLY         | Scope.COMPILE_ONLY              | [(MillTask.COMPILE_ONLY_DEPENDENCIES): "1.0"]  | [:]
        Language.SCALA  | Scope.RUNTIME              | Scope.RUNTIME                   | [(MillTask.RUNTIME_ONLY_DEPENDENCIES): "1.0"]  | [:]
        Language.SCALA  | Scope.TEST_COMPILE_ONLY    | Scope.TEST_RUNTIME              | [:]                                            | [(MillTask.DEPENDENCIES): "1.0"]
        Language.SCALA  | Scope.COMPILE              | Scope.TEST                      | [(MillTask.DEPENDENCIES): "1.0"]               | [:]
        Language.SCALA  | Scope.COMPILE              | Scope.TEST_COMPILE_ONLY         | [(MillTask.DEPENDENCIES): "1.0"]               | [:]
        Language.SCALA  | Scope.COMPILE_ONLY         | Scope.TEST                      | [(MillTask.COMPILE_ONLY_DEPENDENCIES): "1.0"]  | [(MillTask.DEPENDENCIES): "1.0"]
        Language.SCALA  | Scope.COMPILE_ONLY         | Scope.TEST_RUNTIME              | [(MillTask.COMPILE_ONLY_DEPENDENCIES): "1.0"]  | [(MillTask.RUNTIME_ONLY_DEPENDENCIES): "1.0"]
        Language.SCALA  | Scope.RUNTIME              | Scope.TEST                      | [(MillTask.RUNTIME_ONLY_DEPENDENCIES): "1.0"]  | [(MillTask.DEPENDENCIES): "1.0"]
        Language.GROOVY | Scope.ANNOTATION_PROCESSOR | Scope.RUNTIME                   | [(MillTask.DEPENDENCIES): "1.0"]               | [:]
        Language.GROOVY | Scope.ANNOTATION_PROCESSOR | Scope.COMPILE_ONLY              | [(MillTask.COMPILE_ONLY_DEPENDENCIES): "1.0"]  | [:]
    }

    void 'the annotation processors of Java have a version of their own'() {
        given:
        GeneratorContext context = buildGeneratorContext([], { c -> }, new Options(Language.JAVA, TestFramework.JUNIT, BuildTool.MILL))

        when:
        context.addDependency(Dependency.builder().groupId("com.example").artifactId("shared").version("1.0").annotationProcessor())
        context.addDependency(Dependency.builder().groupId("com.example").artifactId("shared").version("2.0").runtime())
        MillBuild build = beanContext.getBean(MillBuildCreator).create(context, [])

        then:
        build.dependencies().find { it.task() == MillTask.ANNOTATION_PROCESSORS }.dependencies().find { it.artifactId == "shared" }.version == "1.0"
        build.dependencies().find { it.task() == MillTask.RUNTIME_ONLY_DEPENDENCIES }.dependencies().find { it.artifactId == "shared" }.version == "2.0"
    }

    void 'only the tests have the version that they ask for with the scopes #main.phases and #test.phases'(Scope main, Scope test, String task, String testTask) {
        given:
        GeneratorContext context = buildGeneratorContext([], { c -> }, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.MILL))
        List<Dependency> others = context.dependencies.toList()
        Dependency application = Dependency.builder().groupId("com.example").artifactId("shared").scope(main).build()
        Dependency tests = Dependency.builder().groupId("com.example").artifactId("shared").version("1.0").scope(test).build()
        Closure<String> buildWith = { List<Dependency> dependencies ->
            GeneratorContext ordered = Spy(context)
            ordered.getDependencies() >> others + dependencies
            build(ordered)
        }
        Closure<List<String>> tasks = { String module, String dependency ->
            (module =~ /def (\w+) = [^=]*?\Q${dependency}\E/).collect { it[1] }
        }

        expect:
        [[application, tests], [tests, application]].every { dependencies ->
            String build = buildWith(dependencies)
            String ofApplication = build.substring(0, build.indexOf("object test"))
            String ofTests = build.substring(build.indexOf("object test"))
            assert tasks(ofApplication, 'mvn"com.example:shared"') == [task]
            assert tasks(ofTests, 'mvn"com.example:shared:1.0"') == [testTask]
            assert build.count("com.example:shared") == 2
            true
        }

        where:
        main               | test                    | task             | testTask
        Scope.COMPILE      | Scope.TEST              | "mvnDeps"        | "mvnDeps"
        Scope.COMPILE      | Scope.TEST_COMPILE_ONLY | "mvnDeps"        | "compileMvnDeps"
        Scope.COMPILE      | Scope.TEST_RUNTIME      | "mvnDeps"        | "runMvnDeps"
        Scope.COMPILE_ONLY | Scope.TEST              | "compileMvnDeps" | "mvnDeps"
        Scope.COMPILE_ONLY | Scope.TEST_RUNTIME      | "compileMvnDeps" | "runMvnDeps"
        Scope.RUNTIME      | Scope.TEST              | "runMvnDeps"     | "mvnDeps"
    }

    void 'the tests get what only the application excludes for the scopes #main.phases and #test.phases'(Scope main, Scope test, List<String> testExclusions, int listed) {
        given:
        GeneratorContext context = buildGeneratorContext([], { c -> }, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.MILL))
        Closure<Dependency.Builder> shared = { Scope scope, String version, List<String> exclusions ->
            Dependency.Builder builder = Dependency.builder().groupId("com.example").artifactId("shared_3").version(version).scope(scope)
            exclusions.each { builder.exclude(Dependency.builder().groupId("com.example").artifactId(it).build()) }
            builder
        }

        when:
        context.addDependency(shared(main, "1.0", ["a"]))
        context.addDependency(shared(test, null, testExclusions))
        String build = build(context)
        String application = build.substring(0, build.indexOf("object test"))
        String tests = build.substring(build.indexOf("object test"))

        then:
        application.count('mvn"com.example:shared_3:1.0".exclude("com.example" -> "a")') == 1
        tests.count('mvn"com.example:shared_3:1.0"') == listed
        !tests.contains('"com.example" -> "a"')

        where:
        main                        | test                             | testExclusions | listed
        Scope.COMPILE               | Scope.TEST                       | []             | 1
        Scope.COMPILE               | Scope.TEST                       | ["b"]          | 1
        Scope.COMPILE               | Scope.TEST                       | ["a"]          | 0
        Scope.COMPILE               | Scope.TEST                       | ["a", "b"]     | 0
        Scope.ANNOTATION_PROCESSOR  | Scope.TEST_ANNOTATION_PROCESSOR  | []             | 1
        Scope.ANNOTATION_PROCESSOR  | Scope.TEST_ANNOTATION_PROCESSOR  | ["b"]          | 1
        Scope.ANNOTATION_PROCESSOR  | Scope.TEST_ANNOTATION_PROCESSOR  | ["a"]          | 0
    }

    void 'the tests cannot have another version of the Micronaut compiler plugin'() {
        given:
        GeneratorContext context = buildGeneratorContext([], { c -> }, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.MILL))

        when:
        context.addDependency(Dependency.builder()
                .groupId("io.micronaut.scala")
                .artifactId(Scala.compilerPlugin(context).artifactId)
                .version("99.0.0")
                .scope(new Scope(Source.TEST, [Phase.SCALA_COMPILER_PLUGIN], 16)))
        build(context)

        then:
        IllegalArgumentException e = thrown()
        e.message.contains("with the version 99.0.0 and with the version ")
    }

    void 'a dependency of the #scope.source source follows the version of Kotlin'(Scope scope, String expected) {
        given:
        GeneratorContext context = buildGeneratorContext([], { c -> }, new Options(Language.KOTLIN, TestFramework.JUNIT, BuildTool.MILL))

        when:
        context.addDependency(Dependency.builder().groupId("org.jetbrains.kotlin").artifactId("kotlin-example").version('${kotlinVersion}').scope(scope))
        String build = build(context)

        then:
        build.contains(expected)
        BuildTestUtil.verifier(BuildTool.MILL, Language.KOTLIN, build)
                .hasDependency("org.jetbrains.kotlin", "kotlin-example", scope, MillDependency.KOTLIN_VERSION, true)

        where:
        scope         || expected
        Scope.COMPILE || 'mvn"org.jetbrains.kotlin:kotlin-example:${kotlinVersion()}"'
        Scope.TEST    || 'mvn"org.jetbrains.kotlin:kotlin-example:${this.kotlinVersion()}"'
    }

    void 'the build adds another compiler plugin of Micronaut Scala with the version #version'(String version, String expected) {
        given:
        GeneratorContext context = buildGeneratorContext([], { c -> }, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.MILL))

        when:
        context.addDependency(Dependency.builder()
                .groupId("io.micronaut.scala")
                .artifactId("micronaut-other-plugin_" + Scala.scalaVersion(context))
                .version(version ?: Scala.compilerPlugin(context).version)
                .scope(Scope.SCALA_COMPILER_PLUGIN)
                .exclude(Dependency.builder().groupId("com.example").artifactId("excluded").build()))
        String build = build(context)

        then:
        build.contains('  def scalacPluginMvnDeps = super.scalacPluginMvnDeps() ++ Seq(\n    mvn"io.micronaut.scala:micronaut-other-plugin_${scalaVersion()}:' + expected + '".exclude("com.example" -> "excluded")\n  )\n')
        build.count('mvn"io.micronaut.scala:micronaut-inject-scala_${scalaVersion()}:$micronautScalaVersion"') == 1

        where:
        version  || expected
        null     || '$micronautScalaVersion'
        "99.0.0" || '99.0.0'
    }

    void 'the version of a dependency is the member of the build that holds it'() {
        when:
        String build = new BuildBuilder(beanContext, BuildTool.MILL).language(Language.SCALA).render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.MILL, Language.SCALA, build)

        then:
        verifier.hasDependency("io.micronaut.scala", "micronaut-runtime-scala", Scope.RUNTIME, MillDependency.MICRONAUT_SCALA_VERSION, true)
        !verifier.hasDependency("io.micronaut.scala", "micronaut-runtime-scala", Scope.RUNTIME, MillDependency.SCALA_VERSION, true)
        !verifier.hasManagedDependency("io.micronaut.scala", "micronaut-runtime-scala", Scope.RUNTIME, "micronaut.scala.version")

        and: 'the bill of materials holds the others'
        verifier.hasManagedDependency("io.micronaut", "micronaut-http-server-netty", Scope.COMPILE, "micronaut.core.version")
        !verifier.hasDependency("io.micronaut", "micronaut-http-server-netty", Scope.COMPILE, "micronaut.core.version", true)
    }

    private String build(GeneratorContext context) {
        buildMill.template(beanContext.getBean(MillBuildCreator).create(context, [])).render().toString()
    }
}
