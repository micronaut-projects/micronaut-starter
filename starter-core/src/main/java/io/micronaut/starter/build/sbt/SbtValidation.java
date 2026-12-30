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
package io.micronaut.starter.build.sbt;

import io.micronaut.starter.feature.validation.ConfigurationValidationBlock;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * How the Micronaut sbt plugin validates the configuration of the application. The plugin itself decides where the
 * report goes and when it has to validate the configuration again.
 *
 * @param enabled Whether sbt validates the configuration before it runs the application or the tests
 * @param options The options of the validator
 * @param environments The environments to validate the configuration for, by the sbt configuration
 * @since 5.3.0
 */
public record SbtValidation(boolean enabled,
                            @NonNull List<String> options,
                            @NonNull Map<String, List<String>> environments) {

    /**
     * @param validation The configuration validation, or {@code null} for the defaults of the plugin
     * @return The settings for sbt
     */
    @NonNull
    public static SbtValidation of(@Nullable ConfigurationValidationBlock validation) {
        if (validation == null) {
            return new SbtValidation(true, List.of(), Map.of());
        }
        return new SbtValidation(!Boolean.FALSE.equals(validation.enabled()), options(validation), environments(validation));
    }

    @NonNull
    private static List<String> options(ConfigurationValidationBlock validation) {
        List<String> options = new ArrayList<>();
        if (validation.suppressions() != null) {
            validation.suppressions().forEach(suppression -> options.addAll(List.of("--suppress", suppression)));
        }
        if (validation.suppressInjectErrors() != null && !validation.suppressInjectErrors().isEmpty()) {
            options.addAll(List.of("--suppress-inject-errors", String.join(",", validation.suppressInjectErrors())));
        }
        if (Boolean.FALSE.equals(validation.failOnNotPresent())) {
            options.add("--no-fail-on-not-present");
        }
        if (Boolean.TRUE.equals(validation.deduceEnvironments())) {
            options.addAll(List.of("--deduce-environments", "true"));
        }
        if (Boolean.TRUE.equals(validation.validateDependencyInjection())) {
            options.add("--validate-dependency-injection");
        }
        if (validation.format() != null) {
            options.addAll(List.of("--format", validation.format()));
        }
        return List.copyOf(options);
    }

    @NonNull
    private static Map<String, List<String>> environments(ConfigurationValidationBlock validation) {
        Map<String, List<String>> environments = new LinkedHashMap<>();
        if (validation.packageValidationEnvironments() != null) {
            environments.put("Compile", validation.packageValidationEnvironments());
        }
        if (validation.devEnvironments() != null) {
            environments.put("MicronautDev", validation.devEnvironments());
        }
        if (validation.testEnvironments() != null) {
            environments.put("Test", validation.testEnvironments());
        }
        return environments;
    }
}
