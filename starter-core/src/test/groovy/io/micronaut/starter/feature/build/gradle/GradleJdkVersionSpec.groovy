package io.micronaut.starter.feature.build.gradle

import io.micronaut.starter.BeanContextSpec
import io.micronaut.starter.application.ApplicationType
import io.micronaut.starter.fixture.CommandOutputFixture
import io.micronaut.starter.options.BuildTool
import io.micronaut.starter.options.JdkVersion
import io.micronaut.starter.options.Language
import io.micronaut.starter.options.Options
import io.micronaut.starter.options.TestFramework

class GradleJdkVersionSpec extends BeanContextSpec  implements CommandOutputFixture {

    void 'java 25 uses gradle 9.6.0'() {
        when:
        Options options = new Options(Language.JAVA,
                TestFramework.JUNIT,
                BuildTool.GRADLE_KOTLIN,
                JdkVersion.JDK_25)
        Map<String, String> output = generate(ApplicationType.DEFAULT, options, [])

        then:
        output.containsKey('.gitattributes')
        output.containsKey('gradlew')
        output.containsKey('gradlew.bat')
        output.containsKey('gradle/wrapper/gradle-wrapper.jar')
        output.containsKey('gradle/wrapper/gradle-wrapper.properties')

        and:

        output[".gitattributes"].contains("gradlew")
        output["gradle/wrapper/gradle-wrapper.properties"]
            .contains("distributionUrl=https\\://services.gradle.org/distributions/gradle-9.6.0-bin.zip")
    }
}
