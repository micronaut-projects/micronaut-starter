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
package io.micronaut.starter.feature

import io.micronaut.starter.ApplicationContextSpec
import io.micronaut.starter.application.ApplicationType
import io.micronaut.starter.feature.aws.Cdk
import io.micronaut.starter.feature.aws.LambdaFunctionUrl
import io.micronaut.starter.fixture.CommandOutputFixture
import io.micronaut.starter.options.BuildTool
import io.micronaut.starter.options.Language
import io.micronaut.starter.options.Options
import io.micronaut.starter.options.TestFramework

/**
 * Generates an application with each feature for Scala, and for each language with Mill. A feature that doesn't support
 * the language or the build tool must be rejected, instead of leaving out a part of the application.
 */
class NewBuildToolFeatureSupportSpec extends ApplicationContextSpec implements CommandOutputFixture {

    private static final List<List> COMBINATIONS = [
            [Language.SCALA, BuildTool.GRADLE_KOTLIN],
            [Language.SCALA, BuildTool.GRADLE],
            [Language.SCALA, BuildTool.SBT],
            [Language.SCALA, BuildTool.MILL],
            [Language.JAVA, BuildTool.MILL],
            [Language.KOTLIN, BuildTool.MILL],
            [Language.GROOVY, BuildTool.MILL]
    ]

    void 'each feature of a #applicationType application works or is rejected for #language with #buildTool'(
            Language language, BuildTool buildTool, ApplicationType applicationType) {
        given:
        Options options = new Options(language, language.defaults.test, buildTool)
        List<String> features = beanContext.getBeansOfType(Feature)
                .findAll { it.visible && it.supports(applicationType) }
                .collect { it.name }

        when:
        Map<String, List<String>> problems = features.collectEntries { [it, problems(applicationType, options, it)] }.findAll { it.value }

        then:
        problems.isEmpty()

        where:
        [[language, buildTool], applicationType] << [COMBINATIONS, ApplicationType.values().toList()].combinations()
    }

    private List<String> problems(ApplicationType applicationType, Options options, String feature) {
        Map<String, String> project
        try {
            project = generate(applicationType, options, [feature])
        } catch (IllegalArgumentException e) {
            return e.message =~ /(?i)support|requires? / ? [] : [e.message]
        }
        List<String> problems = []
        String build = project[options.buildTool.buildFileName]
        if (build == null) {
            // The application is in a module of its own, next to the one with the infrastructure
            return feature in [Cdk.NAME, LambdaFunctionUrl.NAME] ? [] : ["No ${options.buildTool.buildFileName}".toString()]
        }
        problems.addAll(build.readLines().findAll { it.contains("null") || it.contains("@") && it.contains("(") && it =~ /@\w+\.\w+\(/ })
        if (options.language == Language.SCALA) {
            problems.addAll(project.keySet().findAll { it ==~ /.*\.(java|kt|groovy)/ })
            project.findAll { it.key.endsWith(".scala") }.each { path, source ->
                // A template for another language
                problems.addAll(source.readLines().findAll { it.trim().endsWith(";") || it =~ /\bpublic (class|interface|final)\b/ }.collect { "$path: $it".toString() })
            }
        }
        problems
    }

    void "the hidden feature #feature is rejected for another build tool"(String feature) {
        when:
        generate(ApplicationType.DEFAULT, new Options(Language.JAVA, TestFramework.JUNIT, BuildTool.GRADLE), [feature])

        then:
        IllegalArgumentException e = thrown()
        e.message.contains("Feature $feature does not support build tool gradle.")

        where:
        feature << ["sbt", "mill"]
    }
}
