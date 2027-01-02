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

import io.micronaut.core.order.Ordered;
import io.micronaut.starter.build.dependencies.Phase;
import io.micronaut.starter.build.dependencies.Scope;
import io.micronaut.starter.build.dependencies.Source;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * The sbt configurations that a dependency can be added to.
 *
 * @since 5.3.0
 */
public enum SbtConfiguration implements Ordered {
    /**
     * A configuration of the Micronaut sbt plugin. The Micronaut compiler plugin reads it.
     */
    ANNOTATION_PROCESSOR("AnnotationProcessor"),
    /**
     * A configuration of the Micronaut sbt plugin for annotation processors that only the tests have. It extends the one
     * of the application.
     */
    TEST_ANNOTATION_PROCESSOR("TestAnnotationProcessor"),
    COMPILE(null),
    PROVIDED("Provided"),
    RUNTIME("Runtime"),
    TEST("Test"),
    /**
     * A configuration of the Micronaut sbt plugin for the optimizers of Micronaut AOT. The build can only refer to it by
     * its name.
     */
    AOT_PLUGIN("\"micronautOptimizer\""),
    COMPILER_PLUGIN(null);

    @Nullable
    private final String configurationName;

    SbtConfiguration(@Nullable String configurationName) {
        this.configurationName = configurationName;
    }

    /**
     * @return The name of the configuration in {@code build.sbt}, or {@code null} if the build doesn't name it
     */
    @Nullable
    public String getConfigurationName() {
        return configurationName;
    }

    @Override
    public int getOrder() {
        return ordinal();
    }

    /**
     * @param scope The scope of a dependency
     * @return The configuration for the scope, or an empty optional if sbt has none that fits
     */
    @NonNull
    public static Optional<SbtConfiguration> of(@NonNull Scope scope) {
        List<Phase> phases = scope.getPhases();
        if (scope.getSource() == Source.TEST) {
            if (phases.contains(Phase.SCALA_COMPILER_PLUGIN)) {
                // sbt has one configuration for compiler plugins, which the application uses too
                return Optional.empty();
            }
            return Optional.of(phases.contains(Phase.ANNOTATION_PROCESSING) ? TEST_ANNOTATION_PROCESSOR : TEST);
        }
        if (phases.contains(Phase.ANNOTATION_PROCESSING)) {
            return Optional.of(ANNOTATION_PROCESSOR);
        }
        if (phases.contains(Phase.SCALA_COMPILER_PLUGIN)) {
            return Optional.of(COMPILER_PLUGIN);
        }
        if (phases.contains(Phase.AOT_PLUGIN)) {
            return Optional.of(AOT_PLUGIN);
        }
        if (phases.contains(Phase.COMPILATION)) {
            return Optional.of(phases.contains(Phase.RUNTIME) ? COMPILE : PROVIDED);
        }
        if (phases.contains(Phase.RUNTIME)) {
            return Optional.of(RUNTIME);
        }
        return Optional.empty();
    }
}
