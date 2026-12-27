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
package io.micronaut.starter.feature.grpc;

import io.micronaut.starter.application.ApplicationType;
import io.micronaut.starter.feature.Feature;
import io.micronaut.starter.feature.validation.FeatureValidator;
import io.micronaut.starter.options.BuildToolUtils;
import io.micronaut.starter.options.Options;
import jakarta.inject.Singleton;

import java.util.Set;

/**
 * A gRPC application needs a build plugin that generates classes from the protobuf files. A default feature that doesn't
 * support the build tool is left out, so without this validator the application would have no gRPC support.
 *
 * @since 5.3.0
 */
@Singleton
public class GrpcBuildToolValidator implements FeatureValidator {

    @Override
    public void validatePreProcessing(Options options, ApplicationType applicationType, Set<Feature> features) {
        if (applicationType == ApplicationType.GRPC && !BuildToolUtils.hasMicronautPlugin(options.getBuildTool())) {
            throw new IllegalArgumentException("Application type " + applicationType.getName() + " does not support build tool " + options.getBuildTool() + ".");
        }
    }

    @Override
    public void validatePostProcessing(Options options, ApplicationType applicationType, Set<Feature> features) {
    }
}
