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
package io.micronaut.starter.cli.feature.picocli

import io.micronaut.context.ApplicationContext
import io.micronaut.starter.application.ApplicationType
import io.micronaut.starter.cli.CodeGenConfig
import io.micronaut.starter.cli.CommandFixture
import io.micronaut.starter.io.ConsoleOutput
import io.micronaut.starter.options.BuildTool
import io.micronaut.starter.options.Language
import spock.lang.Specification
import spock.lang.TempDir
import spock.util.environment.RestoreSystemProperties

@RestoreSystemProperties
class CreateCommandCommandSpec extends Specification implements CommandFixture {

    @TempDir
    File dir

    ApplicationContext beanContext

    void setup() {
        // The command writes to the current directory
        System.setProperty("user.dir", dir.absolutePath)
    }

    void cleanup() {
        beanContext?.close()
    }

    void 'a command for a #language application'(Language language) {
        given:
        beanContext = ApplicationContext.run()

        when:
        int exitCode = command(language).call()

        then:
        exitCode == 0
        new File(dir, language.getSourcePath("/example/micronaut/GreetCommand")).exists()

        where:
        language << [Language.JAVA, Language.KOTLIN, Language.GROOVY, Language.SCALA]
    }

    void 'without the template for Scala, the command works for the other languages'() {
        given:
        beanContext = ApplicationContext.run(['micronaut.starter.feature.picocli.scala.application.enabled': false])

        when:
        int exitCode = command(Language.JAVA).call()

        then:
        exitCode == 0
        new File(dir, Language.JAVA.getSourcePath("/example/micronaut/GreetCommand")).exists()
    }

    void 'without the template for Scala, the command says why it cannot create a Scala class'() {
        given:
        beanContext = ApplicationContext.run(['micronaut.starter.feature.picocli.scala.application.enabled': false])

        when:
        command(Language.SCALA).call()

        then:
        IllegalStateException e = thrown()
        e.message == "Cannot create a command for a Scala application because the template for it is disabled"
    }

    private CreateCommandCommand command(Language language) {
        // Picocli has no processor for KSP
        generateProject(language, BuildTool.GRADLE, language == Language.KOTLIN ? ["kapt"] : [], ApplicationType.CLI)
        CodeGenConfig config = CodeGenConfig.load(beanContext, dir, ConsoleOutput.NOOP)
        CreateCommandCommand command = beanContext.createBean(CreateCommandCommand, config)
        command.name = "greet"
        command
    }
}
