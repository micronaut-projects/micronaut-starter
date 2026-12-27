package io.micronaut.starter.core.test.feature.agorapulse.console

import io.micronaut.starter.application.ApplicationType
import io.micronaut.starter.options.BuildTool
import io.micronaut.starter.options.Language
import io.micronaut.starter.options.TestFramework
import io.micronaut.starter.test.CommandSpec
import io.micronaut.starter.test.LanguageBuildCombinations
import io.micronaut.starter.test.LanguageBuildTestFrameworkCombinations
import io.micronaut.starter.test.TestFrameworkCombinations
import io.micronaut.starter.util.LanguageUtils
import org.gradle.testkit.runner.BuildResult
import spock.lang.Ignore
import spock.lang.IgnoreIf
import spock.lang.Unroll

@Ignore("agora community features do not support Micronaut Framework 4 yet")
class ConsoleSpec extends CommandSpec {

    @Override
    String getTempDirectoryPrefix() {
        return "agorapulse-micronaut-console"
    }

    @Unroll
    void "test maven agorapulse-micronaut-console with #language and #testFramework"(Language language, TestFramework testFramework) {
        when:
        generateProject(language, BuildTool.MAVEN, ["agorapulse-micronaut-console"], ApplicationType.DEFAULT, testFramework)
        String output = executeMaven("compile test")

        then:
        output?.contains("BUILD SUCCESS")

        where:
        [language, testFramework] << [
                LanguageUtils.supportedLanguages(BuildTool.MAVEN),
                TestFrameworkCombinations.values()
        ].combinations().findAll {
            return LanguageBuildTestFrameworkCombinations.filterByTestFramework(it)
        }
    }

    @Unroll
    void "test gradle agorapulse-micronaut-console with #language and #testFramework"(Language language, BuildTool buildTool, TestFramework testFramework) {
        when:
        generateProject(language, buildTool, ["agorapulse-micronaut-console"], ApplicationType.DEFAULT, testFramework)
        BuildResult result = executeGradle("test")

        then:
        result?.output?.contains("BUILD SUCCESS")

        where:
        [language, buildTool, testFramework] << [
                LanguageBuildCombinations.LANGUAGES,
                BuildTool.valuesGradle().toList(),
                TestFrameworkCombinations.values()
        ].combinations().findAll {
            return LanguageBuildTestFrameworkCombinations.filterByTestFramework(it)
        }
    }
}
