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

import io.micronaut.starter.options.BuildTool
import io.micronaut.starter.options.BuildToolUtils

/**
 * The build tools of the functional tests that generate and build an application for each combination.
 * sbt and Mill are left out to keep the number of builds down: {@code NewBuildToolsSpec} covers them.
 */
class BuildToolCombinations {

    static List<BuildTool> buildTools = (BuildToolUtils.JVM_BUILD_TOOLS - [BuildTool.SBT, BuildTool.MILL]).findAll { b ->
        if (b == BuildTool.MAVEN) {
            return !BuildToolTest.IGNORE_MAVEN
        }
        return true
    }
}
