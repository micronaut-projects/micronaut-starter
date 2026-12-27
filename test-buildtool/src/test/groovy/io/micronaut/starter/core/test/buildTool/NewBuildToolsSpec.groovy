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
import io.micronaut.starter.options.BuildTool
import io.micronaut.starter.options.Language
import io.micronaut.starter.test.CommandSpec
import spock.lang.Retry

/**
 * Generates applications for Scala, sbt and Mill, then builds them and runs their tests.
 */
@Retry // sometimes CI gets connection failure/reset resolving dependencies from Maven central
class NewBuildToolsSpec extends CommandSpec {

    private static final List<BuildTool> SCALA_BUILD_TOOLS = [BuildTool.GRADLE_KOTLIN, BuildTool.GRADLE, BuildTool.SBT, BuildTool.MILL]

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
                return new File(dir, "target/out/jvm/scala-3.9.0/foo/foo-0.1-all.jar").exists()
            case BuildTool.MILL:
                return new File(dir, "out/assembly.dest/out.jar").exists()
            default:
                return new File(dir, "build/libs/foo-0.1-all.jar").exists()
        }
    }
}
