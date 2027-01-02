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
package io.micronaut.starter.build.sbt

import groovy.transform.CompileStatic
import io.micronaut.starter.build.DependencyListVerifier
import io.micronaut.starter.build.dependencies.Scope

import java.util.regex.Matcher
import java.util.regex.Pattern

/**
 * Verifies a {@code build.sbt}.
 */
@CompileStatic
class SbtBuildTestVerifier extends DependencyListVerifier {
    private static final Pattern DEPENDENCY = ~/"([\w.\-]+)" % "([\w.\-]+)" % (?:"([^"]+)"|([\w.]+))\)?(?: % (\w+))?/
    private static final Pattern EXCLUSION = ~/\.exclude\("([^"]+)", "([^"]+)"\)/

    SbtBuildTestVerifier(String template) {
        super(template, declared(template))
    }

    @Override
    String configuration(Scope scope) {
        name(SbtConfiguration.of(scope).orElseThrow())
    }

    private static String name(SbtConfiguration configuration) {
        configuration.configurationName ?: SbtConfiguration.COMPILE.name()
    }

    private static List<Declared> declared(String template) {
        List<Declared> result = []
        template.eachLine { line ->
            Matcher matcher = DEPENDENCY.matcher(line)
            if (matcher.find()) {
                List<String> exclusions = []
                Matcher exclusion = EXCLUSION.matcher(line)
                while (exclusion.find()) {
                    exclusions << (exclusion.group(1) + ':' + exclusion.group(2))
                }
                result << new Declared(matcher.group(5) ?: SbtConfiguration.COMPILE.name(),
                        matcher.group(1), matcher.group(2), matcher.group(3) == "*" ? null : matcher.group(3), matcher.group(4),
                        line.contains(".pomOnly()"), exclusions)
            }
        }
        result
    }
}
