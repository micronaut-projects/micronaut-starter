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
import io.micronaut.starter.application.generator.GeneratorContext
import io.micronaut.starter.build.BuildTestUtil
import io.micronaut.starter.build.BuildTestVerifier
import io.micronaut.starter.build.RepositoryResolver
import io.micronaut.starter.build.dependencies.Dependency
import io.micronaut.starter.build.dependencies.Phase
import io.micronaut.starter.build.dependencies.Scope
import io.micronaut.starter.build.dependencies.Source
import io.micronaut.starter.build.sbt.SbtBuild
import io.micronaut.starter.build.sbt.SbtBuildCreator
import io.micronaut.starter.build.sbt.SbtConfiguration
import io.micronaut.starter.build.sbt.SbtDependency
import io.micronaut.starter.feature.lang.scala.Scala
import io.micronaut.starter.feature.validation.ConfigurationValidationBlock
import io.micronaut.starter.feature.validation.ConfigurationValidationProvider
import io.micronaut.starter.fixture.CommandOutputFixture
import io.micronaut.starter.options.BuildTool
import io.micronaut.starter.options.Language
import io.micronaut.starter.options.Options
import io.micronaut.starter.options.TestFramework
import io.micronaut.starter.rocker.feature.build.sbt.templates.buildSbt
import io.micronaut.starter.template.Writable
import io.micronaut.starter.util.VersionInfo
import spock.lang.Requires
import spock.lang.TempDir

import java.nio.file.Files
import java.nio.file.Path

class SbtSpec extends ApplicationContextSpec implements CommandOutputFixture {

    @TempDir
    Path temporaryDirectory

    void 'an sbt application has the files of the build tool'() {
        when:
        Map<String, String> project = generate(ApplicationType.DEFAULT, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT))

        then:
        project.keySet().containsAll(["sbt", "build.sbt", "project/build.properties", "project/plugins.sbt"])
        project["project/build.properties"] == "sbt.version=$Sbt.SBT_VERSION\n"
        project["project/plugins.sbt"].contains('addSbtPlugin("com.eed3si9n" % "sbt-assembly" % ')
        project["project/plugins.sbt"].contains('addSbtPlugin("com.github.sbt.junit" % "sbt-jupiter-interface" % ')
        project["project/plugins.sbt"].contains('addSbtPlugin("io.micronaut.scala" % "sbt-micronaut" % ')
        project[".gitignore"].contains(".bsp/")

        and: 'no file of another build tool'
        project.keySet().every { !it.contains("gradle") && !it.contains("mvn") && !it.contains("mill") }
    }

    void 'the script runs the sbt version of the build'() {
        expect:
        getClass().getResource("/sbt/sbt").text.contains(Sbt.SBT_VERSION)
    }

    void 'the Micronaut plugin sets up the build'() {
        when:
        String build = new BuildBuilder(beanContext, BuildTool.SBT).render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.SBT, Language.SCALA, build)

        then:
        build.contains('.enablePlugins(MicronautPlugin)\n')
        build.contains("micronautVersion := \"$VersionInfo.micronautVersion\",\n")
        verifier.hasAnnotationProcessor("io.micronaut.serde", "micronaut-serde-processor")
        verifier.hasDependency("io.micronaut", "micronaut-http-server-netty", Scope.COMPILE)
        verifier.hasDependency("io.micronaut.test", "micronaut-test-junit5", Scope.TEST)
        build.contains('Compile / mainClass := Some("example.micronaut.Application")')
        build.contains('assembly / assemblyJarName := s"${name.value}-${version.value}-all.jar"')

        and: 'as with the other build tools, only on demand'
        build.contains('micronautValidationEnabled := false,')

        and: 'nothing that the plugin adds'
        ["micronaut-platform", "micronaut-inject-scala", "micronaut-runtime-scala", "fork", "managedClasspath"].every { !build.contains(it) }

        and: 'nothing that needs a feature'
        ["micronautAotEnabled", "micronautTestResources", "nativeImage", "NativeImagePlugin"].every { !build.contains(it) }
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
        Scope.TEST_ANNOTATION_PROCESSOR || SbtConfiguration.TEST_ANNOTATION_PROCESSOR
    }

    void 'sbt has no configuration for a compiler plugin that only the tests have'() {
        expect: 'so the build fails to generate, instead of having the plugin as a library of the tests'
        SbtConfiguration.of(new Scope(Source.TEST, [Phase.SCALA_COMPILER_PLUGIN], 16)).isEmpty()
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
        scopes                                                      || configuration
        [Scope.COMPILE, Scope.TEST]                                 || SbtConfiguration.COMPILE
        [Scope.COMPILE_ONLY, Scope.TEST]                            || SbtConfiguration.PROVIDED
        [Scope.RUNTIME, Scope.TEST]                                 || SbtConfiguration.RUNTIME
        [Scope.ANNOTATION_PROCESSOR, Scope.TEST_ANNOTATION_PROCESSOR] || SbtConfiguration.ANNOTATION_PROCESSOR
    }

    void 'an annotation processor of the tests is not on the compile classpath of the application'() {
        given:
        def context = buildGeneratorContext([], { c -> }, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT))

        when:
        context.addDependency(Dependency.builder().groupId("com.example").artifactId("processor").version("1.0").testAnnotationProcessor())
        String build = build(context)
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.SBT, Language.SCALA, build)

        then:
        verifier.hasTestAnnotationProcessor("com.example", "processor")
        !verifier.hasAnnotationProcessor("com.example", "processor")
    }

    void 'a module with the scopes #scopes cannot have two versions'(List<Scope> scopes) {
        given:
        def context = buildGeneratorContext([], { c -> }, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT))

        when:
        [scopes, ["1.0", "2.0"]].transpose().each { scope, version ->
            context.addDependency(Dependency.builder().groupId("com.example").artifactId("library").version(version as String).scope(scope as Scope))
        }
        SbtDependency.listOf(context)

        then:
        IllegalArgumentException e = thrown()
        e.message == "The features need com.example:library with the version 2.0 and with the version 1.0, but the build can only have one of them"

        where:
        scopes << [
                [Scope.COMPILE, Scope.TEST],
                [Scope.ANNOTATION_PROCESSOR, Scope.TEST_ANNOTATION_PROCESSOR]
        ]
    }

    void 'the tests cannot have another version of a module than the Micronaut platform defines for the application'() {
        given:
        def context = buildGeneratorContext([], { c -> }, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT))

        when:
        context.addDependency(Dependency.builder().groupId("com.example").artifactId("library").compile())
        context.addDependency(Dependency.builder().groupId("com.example").artifactId("library").version("2.0").test())
        SbtDependency.listOf(context)

        then:
        IllegalArgumentException e = thrown()
        e.message == "The features need com.example:library with the version 2.0 and with the version of the Micronaut platform, but the build can only have one of them"
    }

    void 'the order of two dependencies on a module does not matter for the scope #scope.phases'(Scope scope) {
        given:
        def context = buildGeneratorContext([], { c -> }, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT))
        List<Dependency> others = context.dependencies.toList()
        Closure<List<SbtDependency>> listed = { List<Dependency.Builder> dependencies ->
            def ordered = Spy(context)
            ordered.getDependencies() >> others + dependencies*.build()
            SbtDependency.listOf(ordered).findAll { it.artifactId == "shared_3" }
        }
        Closure<Dependency.Builder> shared = { String version ->
            Dependency.builder().groupId("com.example").artifactId("shared_3").version(version).scope(scope)
        }
        Closure<Dependency> module = { String artifactId -> Dependency.builder().groupId("com.example").artifactId(artifactId).build() }
        Dependency a = module("a")
        Dependency b = module("b")

        expect: 'the version of the only one that asks for one'
        [[shared(null), shared("1.0")], [shared("1.0"), shared(null)]].every { listed(it)*.version == ["1.0"] }

        and: 'nothing excluded that one of them needs'
        [[shared("1.0").exclude(a), shared("1.0")], [shared("1.0"), shared("1.0").exclude(a)],
         [shared("1.0").exclude(a), shared("1.0").exclude(b)], [shared("1.0").exclude(b), shared("1.0").exclude(a)]].every {
            listed(it).size() == 1 && !listed(it)[0].exclusions
        }

        and: 'what both of them exclude, also if only one has a version'
        [[shared(null).exclude(a).exclude(b), shared("1.0").exclude(b)], [shared("1.0").exclude(b), shared(null).exclude(a).exclude(b)]].every {
            listed(it)*.version == ["1.0"] && listed(it)[0].exclusions*.artifactId == ["b"]
        }

        and: 'the same message for two versions'
        [[shared("2.0"), shared("1.0")], [shared("1.0"), shared("2.0")]].every {
            try {
                listed(it)
                false
            } catch (IllegalArgumentException e) {
                e.message == "The features need com.example:shared_3 with the version 2.0 and with the version 1.0, but the build can only have one of them"
            }
        }

        where:
        scope << [Scope.ANNOTATION_PROCESSOR, Scope.SCALA_COMPILER_PLUGIN, Scope.TEST_ANNOTATION_PROCESSOR, Scope.COMPILE]
    }

    void 'a module has every phase that a feature needs for #first.source #first.phases and #second.source #second.phases'(Scope first, Scope second, List<SbtConfiguration> expected) {
        given:
        def context = buildGeneratorContext([], { c -> }, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT))
        List<Dependency> others = context.dependencies.toList()
        Closure<Dependency> shared = { Scope scope, String version ->
            Dependency.builder().groupId("com.example").artifactId("shared").version(version).scope(scope).build()
        }
        Closure withDependencies = { List<Dependency> dependencies ->
            def ordered = Spy(context)
            ordered.getDependencies() >> others + dependencies
            ordered
        }
        // The case that only the tests ask for a version is in a test of its own
        List<List<String>> versions = [["1.0", null], ["1.0", "1.0"]] + (first.source == second.source ? [[null, "1.0"]] : [])

        expect: 'the same for each order and also if only one of them has a version'
        versions.every { firstVersion, secondVersion ->
            List<Dependency> both = [shared(first, firstVersion), shared(second, secondVersion)]
            [both, both.reverse()].every { dependencies ->
                List<SbtDependency> listed = SbtDependency.listOf(withDependencies(dependencies)).findAll { it.artifactId == "shared" }
                assert listed*.configuration == expected
                assert listed.every { it.version == "1.0" }
                true
            }
        }

        where:
        first                   | second                  | expected
        Scope.COMPILE_ONLY      | Scope.RUNTIME           | [SbtConfiguration.COMPILE]
        Scope.COMPILE_ONLY      | Scope.COMPILE           | [SbtConfiguration.COMPILE]
        Scope.COMPILE_ONLY      | Scope.API               | [SbtConfiguration.COMPILE]
        Scope.RUNTIME           | Scope.COMPILE           | [SbtConfiguration.COMPILE]
        Scope.COMPILE_ONLY      | Scope.COMPILE_ONLY      | [SbtConfiguration.PROVIDED]
        Scope.RUNTIME           | Scope.RUNTIME           | [SbtConfiguration.RUNTIME]
        Scope.TEST_COMPILE_ONLY | Scope.TEST_RUNTIME      | [SbtConfiguration.TEST]
        Scope.COMPILE           | Scope.TEST              | [SbtConfiguration.COMPILE]
        Scope.COMPILE_ONLY      | Scope.TEST              | [SbtConfiguration.PROVIDED]
        Scope.COMPILE_ONLY      | Scope.TEST_RUNTIME      | [SbtConfiguration.PROVIDED]
        Scope.RUNTIME           | Scope.TEST              | [SbtConfiguration.RUNTIME]
    }

    void 'the tests cannot ask for a version if the application has the one of the platform with the scopes #main.phases and #test.phases'(Scope main, Scope test) {
        given:
        def context = buildGeneratorContext([], { c -> }, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT))
        List<Dependency> others = context.dependencies.toList()
        Dependency application = Dependency.builder().groupId("com.example").artifactId("shared").scope(main).build()
        Dependency tests = Dependency.builder().groupId("com.example").artifactId("shared").version("1.0").scope(test).build()
        Closure<String> failure = { List<Dependency> dependencies ->
            def ordered = Spy(context)
            ordered.getDependencies() >> others + dependencies
            try {
                SbtDependency.listOf(ordered)
                null
            } catch (IllegalArgumentException e) {
                e.message
            }
        }

        expect:
        [[application, tests], [tests, application]].every {
            failure(it) == "The features need com.example:shared with the version 1.0 and with the version of the Micronaut platform, but the build can only have one of them"
        }

        where:
        main                       | test
        Scope.COMPILE              | Scope.TEST
        Scope.COMPILE              | Scope.TEST_RUNTIME
        Scope.COMPILE_ONLY         | Scope.TEST
        Scope.RUNTIME              | Scope.TEST
        Scope.ANNOTATION_PROCESSOR | Scope.TEST_ANNOTATION_PROCESSOR
    }

    void 'the tests get what only the application excludes for the scopes #main.phases and #test.phases'(Scope main, Scope test, List<String> testExclusions, List<List> expected) {
        given:
        def context = buildGeneratorContext([], { c -> }, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT))
        Closure<Dependency.Builder> shared = { Scope scope, String version, List<String> exclusions ->
            Dependency.Builder builder = Dependency.builder().groupId("com.example").artifactId("shared_3").version(version).scope(scope)
            exclusions.each { builder.exclude(Dependency.builder().groupId("com.example").artifactId(it).build()) }
            builder
        }

        when:
        context.addDependency(shared(main, "1.0", ["a"]))
        context.addDependency(shared(test, null, testExclusions))
        List<SbtDependency> listed = SbtDependency.listOf(context).findAll { it.artifactId == "shared_3" }

        then:
        listed.collect { [it.configuration, it.version, it.exclusions*.artifactId ?: []] } == expected

        where:
        main                       | test                            | testExclusions | expected
        Scope.COMPILE              | Scope.TEST                      | []             | [[SbtConfiguration.COMPILE, "1.0", ["a"]], [SbtConfiguration.TEST, "1.0", []]]
        Scope.COMPILE              | Scope.TEST                      | ["b"]          | [[SbtConfiguration.COMPILE, "1.0", ["a"]], [SbtConfiguration.TEST, "1.0", ["b"]]]
        Scope.COMPILE              | Scope.TEST                      | ["a"]          | [[SbtConfiguration.COMPILE, "1.0", ["a"]]]
        Scope.COMPILE              | Scope.TEST                      | ["a", "b"]     | [[SbtConfiguration.COMPILE, "1.0", ["a"]]]
        Scope.ANNOTATION_PROCESSOR | Scope.TEST_ANNOTATION_PROCESSOR | []             | [[SbtConfiguration.ANNOTATION_PROCESSOR, "1.0", ["a"]], [SbtConfiguration.TEST_ANNOTATION_PROCESSOR, "1.0", []]]
        Scope.ANNOTATION_PROCESSOR | Scope.TEST_ANNOTATION_PROCESSOR | ["b"]          | [[SbtConfiguration.ANNOTATION_PROCESSOR, "1.0", ["a"]], [SbtConfiguration.TEST_ANNOTATION_PROCESSOR, "1.0", ["b"]]]
        Scope.ANNOTATION_PROCESSOR | Scope.TEST_ANNOTATION_PROCESSOR | ["a"]          | [[SbtConfiguration.ANNOTATION_PROCESSOR, "1.0", ["a"]]]
    }

    void 'the build adds the compiler plugin #artifactId of a feature'(String artifactId, String expected) {
        given:
        def context = buildGeneratorContext([], { c -> }, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT))
        String id = artifactId.replace("SCALA_VERSION", Scala.scalaVersion(context))

        when:
        context.addDependency(Dependency.builder().groupId("com.example").artifactId(id).version("1.0").scope(Scope.SCALA_COMPILER_PLUGIN))
        String build = build(context)

        then:
        build.contains(expected)

        where:
        artifactId             || expected
        "plugin_SCALA_VERSION" || 'addCompilerPlugin(("com.example" % "plugin" % "1.0").cross(CrossVersion.full)),'
        "plugin_3"             || 'addCompilerPlugin("com.example" % "plugin_3" % "1.0"),'
    }

    void 'the build excludes what a feature excludes from the compiler plugin #artifactId'(String artifactId, String expected) {
        given:
        def context = buildGeneratorContext([], { c -> }, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT))

        when:
        context.addDependency(Dependency.builder()
                .groupId("com.example")
                .artifactId(artifactId.replace("SCALA_VERSION", Scala.scalaVersion(context)))
                .version("1.0")
                .scope(Scope.SCALA_COMPILER_PLUGIN)
                .exclude(Dependency.builder().groupId("com.example").artifactId("excluded").build()))

        then:
        build(context).contains(expected)

        where:
        artifactId             || expected
        "plugin_SCALA_VERSION" || 'addCompilerPlugin(("com.example" % "plugin" % "1.0").cross(CrossVersion.full).exclude("com.example", "excluded")),'
        "plugin_3"             || 'addCompilerPlugin(("com.example" % "plugin_3" % "1.0").exclude("com.example", "excluded")),'
    }

    void 'the bill of materials holds the version of a dependency'() {
        when:
        String build = new BuildBuilder(beanContext, BuildTool.SBT).render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.SBT, Language.SCALA, build)

        then:
        verifier.hasManagedDependency("io.micronaut", "micronaut-http-server-netty", Scope.COMPILE, "micronaut.core.version")
        !verifier.hasDependency("io.micronaut", "micronaut-http-server-netty", Scope.COMPILE, "micronaut.core.version", true)
    }

    @Requires({ os.linux || os.macOs })
    void 'the script downloads the launcher to a home directory with a space in its name'() {
        given:
        Path home = Files.createDirectory(temporaryDirectory.resolve("home directory"))
        Path bin = Files.createDirectory(temporaryDirectory.resolve("bin"))
        Path script = Files.writeString(temporaryDirectory.resolve("sbt"), getClass().getResource("/sbt/sbt").text)

        and: 'a curl that has no launcher to offer, so nothing runs after the download'
        Files.writeString(bin.resolve("curl"), "#!/bin/sh\nexit 22\n").toFile().setExecutable(true)

        when:
        ProcessBuilder builder = new ProcessBuilder("bash", script.toString(), "--batch", "--server", "about")
                .directory(Files.createDirectory(temporaryDirectory.resolve("project")).toFile())
                .redirectErrorStream(true)
        builder.environment().put("HOME", home.toString())
        builder.environment().put("PATH", bin.toString() + File.pathSeparator + System.getenv("PATH"))
        Process process = builder.start()
        process.inputStream.text
        process.waitFor()

        then:
        Files.isDirectory(home.resolve(".cache/sbt/boot/sbt-launch/$Sbt.SBT_VERSION"))
        temporaryDirectory.resolve("project").toFile().list().length == 0
    }

    void 'the graalvm feature enables the plugin for native executables'() {
        when:
        String build = new BuildBuilder(beanContext, BuildTool.SBT).features(["graalvm"]).render()

        then:
        build.contains('.enablePlugins(MicronautPlugin, NativeImagePlugin)\n')
        build.contains('nativeImageInstalled := true,')
    }

    void 'the validation of the configuration accepts what Test Resources needs'() {
        when:
        String build = generate(ApplicationType.DEFAULT, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT), ["data-jdbc", "postgres"])["build.sbt"]

        then:
        build.contains('micronautValidationEnabled := false,')
        build.contains('micronautValidationOptions := Seq("--suppress", "datasources.default.db-type"),')
        !build.contains('micronautValidationEnvironments')
    }

    void 'the build has the settings for the validation of the configuration'() {
        given:
        ConfigurationValidationBlock validation = ConfigurationValidationBlock.builder()
                .enabled(true)
                .suppressions(["datasources.default.db-type", 'a "quoted" one\\.*'])
                .suppressInjectErrors(["example.A", "example.B"])
                .failOnNotPresent(false)
                .deduceEnvironments(true)
                .validateDependencyInjection(true)
                .format("json")
                .packageValidationEnvironments(["prod"])
                .devEnvironments([])
                .testEnvironments(["integration", "local"])
                .build()
        Sbt sbt = new Sbt(beanContext.getBean(SbtBuildCreator), beanContext.getBean(RepositoryResolver), { validation } as ConfigurationValidationProvider)
        GeneratorContext context = buildGeneratorContext([], { c -> }, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT))

        when:
        Writable extension = sbt.micronautPlugin(context).extension()
        ByteArrayOutputStream output = new ByteArrayOutputStream()
        extension.write(output)

        then: 'the plugin validates its own environments too, also where the starter adds none'
        output.toString() == '''\
micronautValidationOptions := Seq("--suppress", "datasources.default.db-type", "--suppress", "a \\"quoted\\" one\\\\.*", "--suppress-inject-errors", "example.A,example.B", "--no-fail-on-not-present", "--deduce-environments", "true", "--validate-dependency-injection", "--format", "json"),
Compile / micronautValidationEnvironments ++= Seq("prod"),
Test / micronautValidationEnvironments ++= Seq("integration", "local"),
'''
    }

    void 'the micronaut-aot feature turns the optimizations on with #features'(List<String> features, boolean security) {
        when:
        Map<String, String> project = generate(ApplicationType.DEFAULT, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT), features)

        then:
        project["build.sbt"].contains('micronautAotEnabled := true,')

        and: 'the plugin has the standard optimizers and their settings'
        project["build.sbt"].contains('"io.micronaut.security" % "micronaut-security-aot" % "*" % "micronautOptimizer"') == security
        project.keySet().every { !it.startsWith("aot-") }

        where:
        features                                       || security
        ["micronaut-aot"]                              || false
        ["micronaut-aot", "security-jwt"]              || true
        ["micronaut-aot", "graalvm", "security-oauth2"] || true
    }

    void 'a database for #features comes from Test Resources with the modules #modules'(List<String> features, String modules) {
        when:
        Map<String, String> project = generate(ApplicationType.DEFAULT, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT), features)
        String build = project["build.sbt"]

        then:
        build.contains('micronautTestResourcesEnabled := true,')
        modules ? build.contains("micronautTestResourcesModules := Seq($modules),") : !build.contains('micronautTestResourcesModules')

        and: 'the plugin adds the client'
        !build.contains('micronaut-test-resources-client')
        !build.contains('testcontainers')

        where:
        features                                || modules
        ["data-jdbc", "postgres"]               || null
        ["jdbc-hikari", "postgres"]             || '"jdbc-postgresql"'
        ["r2dbc", "mysql"]                      || '"r2dbc-mysql"'
        ["opensearch-restclient"]               || '"opensearch"'
        ["jdbc-hikari", "postgres", "opensearch-restclient"] || '"jdbc-postgresql", "opensearch"'
    }

    void 'the server of Test Resources gets the JDBC driver of #features from the tests'(List<String> features, boolean expected) {
        when:
        String build = new BuildBuilder(beanContext, BuildTool.SBT).features(features).render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.SBT, Language.SCALA, build)

        then:
        verifier.hasDependency("org.postgresql", "postgresql", Scope.TEST) == expected

        where:
        features                                              || expected
        ["data-r2dbc", "postgres"]                            || true
        ["data-hibernate-reactive", "postgres"]               || true
        ["data-jdbc", "postgres"]                             || false
    }

    void 'Testcontainers replaces Test Resources'() {
        when:
        String build = new BuildBuilder(beanContext, BuildTool.SBT).features(["data-jdbc", "postgres", "testcontainers"]).render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.SBT, Language.SCALA, build)

        then:
        verifier.hasDependency("org.testcontainers", "testcontainers-postgresql", Scope.TEST)
        !build.contains('micronautTestResources')
    }

    void 'the plugin adds the control panel to development mode'() {
        when:
        Map<String, String> project = generate(ApplicationType.DEFAULT, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT), ["control-panel"])

        then:
        project["build.sbt"].contains('"io.micronaut" % "micronaut-management" % "*",')
        !project["build.sbt"].contains('control-panel')
        project.keySet().any { it.startsWith("src/main/resources/application-dev") }
    }

    void 'the archive for AWS Lambda has no native executable'() {
        when:
        generate(ApplicationType.DEFAULT, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT), ["aws-lambda", "graalvm"])

        then:
        IllegalArgumentException e = thrown()
        e.message == "sbt, AWS Lambda and GraalVM are not yet supported"
    }

    void 'the #feature feature needs a plugin that sbt lacks'(String feature) {
        when:
        generate(ApplicationType.DEFAULT, new Options(Language.SCALA, TestFramework.JUNIT, BuildTool.SBT), [feature])

        then:
        IllegalArgumentException e = thrown()
        e.message.contains("Feature $feature does not support build tool sbt.")

        where:
        feature << ["crac", "jib", "github-workflow-docker-registry", "github-workflow-graal-docker-registry"]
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

    private String build(GeneratorContext context) {
        SbtBuild build = beanContext.getBean(SbtBuildCreator).create(context, [])
        buildSbt.template(context.project, context.features, build).render().toString()
    }
}
