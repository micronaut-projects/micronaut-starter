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

import groovy.transform.AutoFinal
import groovy.transform.Memoized
import io.micronaut.starter.options.BuildTool
import io.micronaut.starter.options.Language
import io.micronaut.starter.options.TestFramework

@AutoFinal
class LanguageBuildTestFrameworkCombinations {

    /**
     *
     * @return a List where each element is the list is a triple of [{@link Language}, {@link BuildTool}, {@link io.micronaut.starter.options.TestFramework}]
     */
    @Memoized
    static List combinations(List<String> features = null) {
        (features
                ? [LanguageBuildCombinations.LANGUAGES, BuildToolCombinations.buildTools, TestFrameworkCombinations.values(), features].combinations()
                : [LanguageBuildCombinations.LANGUAGES, BuildToolCombinations.buildTools, TestFrameworkCombinations.values()].combinations()).findAll {
            !LanguageBuildCombinations.IS_KOTLIN_MAVEN.apply(it)
        }.findAll {
            return filterByTestFramework(it)
        }
    }


    static boolean filterByTestFramework(List it) {
        int languageIndex = 0; if (it.size() >= 4) {
            languageIndex = 1
        }
        int testFrameworkIndex = 2
        if (it.size() >= 4) {
            testFrameworkIndex =  3
        }
        if (it.size() == 2) {
            testFrameworkIndex =  1
        }
        // Keep this matrix JVM-only; use pythonCombinations() for supported Python features.
        if (it[languageIndex] == Language.PYTHON ||
                (it.size() >= 3 && it[it.size() >= 4 ? 2 : 1] == BuildTool.PYRONAUT)) {
            return false
        }
        if (it[languageIndex] == Language.SCALA) {
            return false
        }
        return (it[languageIndex] != Language.KOTLIN && it[testFrameworkIndex] != TestFramework.KOTEST) ||
                    (it[languageIndex] == Language.KOTLIN && it[testFrameworkIndex] == TestFramework.KOTEST)
    }

    static List<List> pythonCombinations(List<String> features = null) {
        features
                ? [Language.PYTHON, BuildTool.PYRONAUT, TestFramework.PYTEST, features].combinations()
                : [[Language.PYTHON, BuildTool.PYRONAUT, TestFramework.PYTEST]]
    }
}
