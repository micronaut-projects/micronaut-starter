/*
 * Copyright 2017-2021 original authors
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
package io.micronaut.starter.test

import io.micronaut.context.ApplicationContext
import io.micronaut.core.util.functional.ThrowingSupplier
import io.micronaut.starter.application.ApplicationType
import io.micronaut.starter.application.Project
import io.micronaut.starter.application.generator.ProjectGenerator
import io.micronaut.starter.feature.build.MicronautDevelocity
import io.micronaut.starter.io.ConsoleOutput
import io.micronaut.starter.io.FileSystemOutputHandler
import io.micronaut.starter.io.OutputHandler
import io.micronaut.starter.options.BuildTool
import io.micronaut.starter.options.JdkVersion
import io.micronaut.starter.options.Language
import io.micronaut.starter.options.MicronautJdkVersionConfiguration
import io.micronaut.starter.options.Options
import io.micronaut.starter.options.TestFramework
import io.micronaut.starter.util.NameUtils
import io.micronaut.starter.util.VersionInfo
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import spock.lang.AutoCleanup
import spock.lang.Shared
import spock.lang.Specification
import spock.util.environment.OperatingSystem

import java.nio.file.Files
import java.time.Duration
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

abstract class CommandSpec extends Specification {
    private static final String ENV_JAVA_HOME = "JAVA_HOME"
    private static final String ENV_PYRONAUT_COMMAND = "PYRONAUT_COMMAND"
    private static final Pattern ANSI_SEQUENCE = ~/\u001B\[[;\d]*[A-Za-z]/

    @Shared
    @AutoCleanup
    ApplicationContext beanContext

    @Shared
    GradleRunner gradleRunner = GradleRunner.create()

    abstract String getTempDirectoryPrefix()

    File dir

    void setupSpec() {
        beanContext = ApplicationContext.run(getConfiguration())
    }

    void setup() {
        dir = Files.createTempDirectory(tempDirectoryPrefix).toFile()
    }

    void cleanup() {
        dir.delete()
    }

    Map<String, Object> getConfiguration() {
        return Collections.EMPTY_MAP
    }

    String executeBuild(BuildTool buildTool, String command) {
        String output = null
        if (buildTool.isGradle()) {
            output = executeGradle(command, '--build-cache').getOutput()
        } else if (buildTool == BuildTool.MAVEN) {
            output = executeMaven(command)
        } else if (buildTool == BuildTool.PYRONAUT) {
            executePyronaut("install")
            output = executePyronaut(command)
        } else if (buildTool == BuildTool.SBT) {
            // The generated launcher is a shell script, so Windows needs an installed sbt
            output = executeScript("${OperatingSystem.current.isWindows() ? 'cmd.exe /c sbt' : './sbt'} --batch --server ${command}")
        } else if (buildTool == BuildTool.MILL) {
            output = executeScript("${OperatingSystem.current.isWindows() ? 'cmd.exe /c mill.bat' : './mill'} --no-server ${command}")
        }
        return output
    }

    boolean buildSucceeded(BuildTool buildTool, String output) {
        if (buildTool == BuildTool.SBT) {
            return output.contains("[success]") && !output.contains("[error]")
        }
        if (buildTool == BuildTool.MILL) {
            return output.contains(", SUCCESS]")
        }
        buildTool == BuildTool.PYRONAUT
                ? output.contains("Processing completed") || output.toLowerCase(Locale.ROOT).contains("passed")
                : output.contains("BUILD SUCCESS")
    }

    String executePyronaut(String command, int timeoutSeconds = 180) {
        String executable = System.getenv(ENV_PYRONAUT_COMMAND) ?: "pyronaut"
        executeProcess([executable] + command.tokenize(" "), timeoutSeconds)
    }

    /**
     * Runs a script of the project, which downloads the build tool the first time. Continuous integration can turn on
     * the colors of a build tool, which split the text that a test looks for, so the output is without them.
     */
    String executeScript(String command, int timeoutSeconds = 600) {
        ANSI_SEQUENCE.matcher(executeProcess(command.tokenize(" "), timeoutSeconds)).replaceAll("")
    }

    private String executeProcess(List<String> command, int timeoutSeconds) {
        String[] args = command
        Process process = new ProcessBuilder(args)
                .directory(dir)
                .redirectErrorStream(true)
                .start()
        StringBuilder output = new StringBuilder()
        def thread = process.consumeProcessOutputStream(output)
        if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            throw new IllegalStateException("Command timed out: ${command.join(' ')}")
        }
        thread.join(Duration.ofSeconds(5).toMillis())
        if (process.exitValue() != 0) {
            throw new IllegalStateException("Command ${command.join(' ')} failed with exit code ${process.exitValue()}:\n${output}")
        }
        output.toString()
    }

    BuildResult executeGradle(String... arguments) {
        BuildResult result =
                gradleRunner.withProjectDir(dir)
                        .withArguments(arguments)
                        .forwardOutput()
                        .build()
        return result
    }

    String executeMaven(String command, int timeoutSeconds = 180) {
        if (OperatingSystem.current.isWindows()) {
            command = dir.getAbsolutePath() + "\\" + "mvnw.bat clean " + command
        } else {
            command = "./mvnw clean " + command
        }
        String[] args = command.split(" ")
        ProcessBuilder pb = new ProcessBuilder(args)
        Map<String, String> env = pb.environment()
        String javaHome = System.getenv(ENV_JAVA_HOME)
        if (javaHome) {
            env[ENV_JAVA_HOME] = javaHome
        }

        Process process = pb.directory(dir).start()

        StringBuilder output = new StringBuilder()
        def thread = process.consumeProcessOutputStream(output)
        try {
            thread.join(Duration.ofSeconds(timeoutSeconds).toMillis())
        } catch (InterruptedException e) {
        }

        try {
            return output.toString()
        } finally {
            process.destroy()
        }
    }

    void generateProject(Language lang,
                         BuildTool buildTool = BuildTool.DEFAULT_OPTION,
                         List<String> features = [],
                         ApplicationType applicationType = ApplicationType.DEFAULT,
                         TestFramework testFramework = lang.getDefaults().test,
                         boolean addMicronautGradleEnterpriseFeature = true,
                         JdkVersion maxJdkVersion = MicronautJdkVersionConfiguration.DEFAULT_OPTION) {
        if (addMicronautGradleEnterpriseFeature) {
        //    features += [MicronautDevelocity.NAME]
        }
        JdkVersion jdkVersion = VersionInfo.getJavaVersion()
        if (jdkVersion.greaterThanEqual(maxJdkVersion)) {
            jdkVersion = maxJdkVersion
        }
        beanContext.getBean(ProjectGenerator).generate(applicationType,
                NameUtils.parse("example.micronaut.foo"),
                new Options(lang, testFramework, buildTool, jdkVersion),
                io.micronaut.starter.application.OperatingSystem.LINUX,
                features,
                new FileSystemOutputHandler(dir, ConsoleOutput.NOOP),
                ConsoleOutput.NOOP
        )
    }

    void generateProjectForVersion(
            Language lang,
            JdkVersion jdkVersion,
            BuildTool buildTool = BuildTool.DEFAULT_OPTION,
            List<String> features = [],
            ApplicationType applicationType = ApplicationType.DEFAULT,
            TestFramework testFramework = lang.getDefaults().test,
            boolean addMicronautGradleEnterpriseFeature = true
    ) {
        if (addMicronautGradleEnterpriseFeature) {
        //    features += [MicronautDevelocity.NAME]
        }
        beanContext.getBean(ProjectGenerator).generate(applicationType,
                NameUtils.parse("example.micronaut.foo"),
                new Options(lang, testFramework, buildTool, jdkVersion),
                io.micronaut.starter.application.OperatingSystem.LINUX,
                features,
                new FileSystemOutputHandler(dir, ConsoleOutput.NOOP),
                ConsoleOutput.NOOP
        )
    }

    void generateProject(Project project,
                         Language lang,
                         BuildTool buildTool = BuildTool.DEFAULT_OPTION,
                         List<String> features = [],
                         ApplicationType applicationType = ApplicationType.DEFAULT,
                         TestFramework testFramework = null) {
        beanContext.getBean(ProjectGenerator).generate(applicationType,
                project,
                new Options(lang, testFramework, buildTool),
                io.micronaut.starter.application.OperatingSystem.LINUX,
                features,
                new FileSystemOutputHandler(dir, ConsoleOutput.NOOP),
                ConsoleOutput.NOOP
        )
    }

    ThrowingSupplier<OutputHandler, IOException> getOutputHandler(ConsoleOutput consoleOutput) {
        return { -> new FileSystemOutputHandler(dir, consoleOutput) }
    }

}
