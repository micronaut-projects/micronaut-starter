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
package io.micronaut.starter.cli.test

import io.micronaut.starter.cli.CodeGenConfig
import io.micronaut.starter.cli.command.project.bean.CreateBeanCommand
import io.micronaut.starter.cli.command.project.job.CreateJobCommand
import io.micronaut.starter.cli.command.project.test.CreateTestCommand
import io.micronaut.starter.cli.feature.messaging.mqtt.CreateMqttPublisher
import io.micronaut.starter.cli.feature.messaging.mqtt.CreateMqttSubscriber
import io.micronaut.starter.cli.feature.messaging.nats.CreateNatsListener
import io.micronaut.starter.cli.feature.messaging.nats.CreateNatsProducer
import io.micronaut.starter.cli.feature.other.CreateClientCommand
import io.micronaut.starter.cli.feature.server.controller.CreateControllerCommand
import io.micronaut.starter.cli.feature.server.websocket.CreateWebsocketClientCommand
import io.micronaut.starter.cli.feature.server.websocket.CreateWebsocketServerCommand
import io.micronaut.starter.io.ConsoleOutput
import io.micronaut.starter.options.BuildTool
import io.micronaut.starter.options.Language
import io.micronaut.starter.test.CommandSpec

/**
 * Creates a source of each kind in a Scala application, then compiles them and runs the created tests.
 */
class CreateScalaSourcesSpec extends CommandSpec {

    void "the sources that the CLI creates for Scala compile and their tests pass with #buildTool"(BuildTool buildTool) {
        given:
        generateProject(Language.SCALA, buildTool, ["websocket", "http-client", "nats", "mqtt"])
        CodeGenConfig config = CodeGenConfig.load(beanContext, dir, ConsoleOutput.NOOP)
        def output = getOutputHandler(ConsoleOutput.NOOP)
        ConsoleOutput console = ConsoleOutput.NOOP

        when:
        List<Integer> exitCodes = [
                new CreateControllerCommand(config, output, console, []).tap { controllerName = "Greeting" },
                new CreateBeanCommand(config, output, console).tap { beanName = "Library" },
                new CreateJobCommand(config, output, console).tap { jobName = "Cleanup" },
                new CreateTestCommand(config, output, console).tap { testName = "Library" },
                new CreateClientCommand(config, output, console).tap { clientName = "Books" },
                new CreateWebsocketClientCommand(config, output, console).tap { clientName = "ChatRoom" },
                new CreateWebsocketServerCommand(config, output, console, []).tap { serverName = "ChatRoom" },
                new CreateNatsListener(config, output, console).tap { listenerName = "NatsBooks" },
                new CreateNatsProducer(config, output, console).tap { producerName = "NatsSender" },
                new CreateMqttSubscriber(config, output, console).tap { listenerName = "MqttBooks" },
                new CreateMqttPublisher(config, output, console).tap { publisherName = "MqttSender" }
        ]*.call()

        then:
        exitCodes.every { it == 0 }
        ["GreetingController", "Library", "Cleanup", "BooksClient", "ChatRoomClient", "ChatRoomServer",
         "NatsBooks", "NatsSender", "MqttBooks", "MqttSender"].every { new File(dir, "src/main/scala/example/micronaut/${it}.scala").exists() }
        ["GreetingControllerTest", "LibraryTest"].every { new File(dir, "src/test/scala/example/micronaut/${it}.scala").exists() }

        when:
        String result = executeBuild(buildTool, "test")

        then:
        buildSucceeded(buildTool, result)

        where:
        buildTool << [BuildTool.GRADLE_KOTLIN, BuildTool.SBT, BuildTool.MILL]
    }

    @Override
    String getTempDirectoryPrefix() {
        "test-createscalasources"
    }
}
