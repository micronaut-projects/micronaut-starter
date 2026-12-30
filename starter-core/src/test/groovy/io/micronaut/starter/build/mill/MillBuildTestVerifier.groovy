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
package io.micronaut.starter.build.mill

import groovy.transform.CompileStatic
import io.micronaut.starter.build.DependencyListVerifier
import io.micronaut.starter.build.dependencies.Scope
import io.micronaut.starter.build.dependencies.Source
import io.micronaut.starter.options.Language

import java.util.regex.Matcher
import java.util.regex.Pattern

/**
 * Verifies a {@code build.mill}.
 */
@CompileStatic
class MillBuildTestVerifier extends DependencyListVerifier {
    private static final String TEST = "test."
    private static final String BOM = "bomMvnDeps"
    private static final Pattern TASK = ~/^\s*def (\w+)(?:: [^=]+)? =/
    private static final Pattern DEPENDENCY = ~/mvn"([\w.\-]+):+([\w.\-]+)(?::([^"]+))?"/
    private static final Pattern VERSION_NAME = ~/\$\{?(?:this\.)?(\w+)(?:\(\))?\}?/
    private static final Pattern EXCLUSION = ~/\.exclude\("([^"]+)" -> "([^"]+)"\)/

    private final Language language

    MillBuildTestVerifier(String template, Language language) {
        super(template, declared(template))
        this.language = language
    }

    @Override
    boolean hasTestAnnotationProcessor(String groupId, String artifactId) {
        // The Groovy compiler reads the processors from the compile classpath, which the tests don't share with the application
        language == Language.GROOVY
                ? hasDependency(groupId, artifactId, Scope.TEST_ANNOTATION_PROCESSOR)
                : super.hasTestAnnotationProcessor(groupId, artifactId)
    }

    @Override
    String configuration(Scope scope) {
        String task = MillTask.of(scope, language).orElseThrow().taskName
        scope.source == Source.TEST ? TEST + task : task
    }

    private static List<Declared> declared(String template) {
        List<Declared> result = []
        String prefix = ""
        String task = null
        template.eachLine { line ->
            if (line.contains("object test extends")) {
                prefix = TEST
            } else if (line.startsWith("trait ")) {
                prefix = ""
            }
            Matcher definition = TASK.matcher(line)
            if (definition.find()) {
                task = definition.group(1)
            }
            Matcher matcher = DEPENDENCY.matcher(line)
            if (matcher.find()) {
                List<String> exclusions = []
                Matcher exclusion = EXCLUSION.matcher(line)
                while (exclusion.find()) {
                    exclusions << (exclusion.group(1) + ':' + exclusion.group(2))
                }
                String version = matcher.group(3)
                Matcher name = VERSION_NAME.matcher(version ?: "")
                String versionName = name.matches() ? name.group(1) : null
                result << new Declared(prefix + task, matcher.group(1), matcher.group(2), versionName ? null : version, versionName, task == BOM, exclusions)
            }
        }
        result
    }
}
