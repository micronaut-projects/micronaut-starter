/*
 * Copyright 2017-2022 original authors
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
package io.micronaut.starter.feature.ci.workflows;

import io.micronaut.starter.feature.JvmFeature;
import org.jspecify.annotations.NonNull;
import io.micronaut.starter.application.ApplicationType;
import io.micronaut.starter.application.generator.GeneratorContext;
import io.micronaut.starter.feature.Category;
import io.micronaut.starter.options.BuildTool;
import io.micronaut.starter.options.BuildToolUtils;

public abstract class CIWorkflowFeature implements JvmFeature {

    @Override
    public boolean isPreview() {
        return true;
    }

    @Override
    public boolean supports(ApplicationType applicationType) {
        return true;
    }

    @Override
    public String getCategory() {
        return Category.CICD;
    }

    /**
     * The workflows run the tasks and publish the images of the Micronaut Gradle and Maven plugins, unless a workflow says
     * that it supports more build tools.
     */
    @Override
    public boolean supports(BuildTool buildTool) {
        return JvmFeature.super.supports(buildTool) && BuildToolUtils.hasMicronautPlugin(buildTool);
    }

    @NonNull
    public abstract String getWorkflowFileName(GeneratorContext generatorContext);

}
