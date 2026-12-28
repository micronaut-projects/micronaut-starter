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
package io.micronaut.starter.build.mill;

import io.micronaut.starter.build.dependencies.Phase;
import io.micronaut.starter.build.dependencies.Scope;
import io.micronaut.starter.options.Language;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Optional;

/**
 * The Mill tasks that list the dependencies of a module.
 *
 * @since 5.3.0
 */
public enum MillTask {
    SCALA_COMPILER_PLUGINS("scalacPluginMvnDeps"),
    ANNOTATION_PROCESSORS("annotationProcessorsMvnDeps"),
    KOTLIN_SYMBOL_PROCESSORS("kotlinSymbolProcessors"),
    DEPENDENCIES("mvnDeps"),
    COMPILE_ONLY_DEPENDENCIES("compileMvnDeps"),
    RUNTIME_ONLY_DEPENDENCIES("runMvnDeps");

    private final String taskName;

    MillTask(String taskName) {
        this.taskName = taskName;
    }

    /**
     * @return The name of the task in {@code build.mill}
     */
    @NonNull
    public String getTaskName() {
        return taskName;
    }

    /**
     * @param scope The scope of a dependency
     * @param language The language of the application
     * @return The task for the scope in the application or in its tests, depending on the source of the scope, or an
     * empty optional if Mill has none that fits
     */
    @NonNull
    public static Optional<MillTask> of(@NonNull Scope scope, @NonNull Language language) {
        List<Phase> phases = scope.getPhases();
        if (phases.contains(Phase.ANNOTATION_PROCESSING)) {
            return Optional.of(annotationProcessorTask(language));
        }
        if (phases.contains(Phase.SCALA_COMPILER_PLUGIN)) {
            return Optional.of(SCALA_COMPILER_PLUGINS);
        }
        if (phases.contains(Phase.COMPILATION)) {
            return Optional.of(phases.contains(Phase.RUNTIME) ? DEPENDENCIES : COMPILE_ONLY_DEPENDENCIES);
        }
        if (phases.contains(Phase.RUNTIME)) {
            return Optional.of(RUNTIME_ONLY_DEPENDENCIES);
        }
        return Optional.empty();
    }

    /**
     * @param language The language of the application
     * @return The task that lists the annotation processors
     */
    @NonNull
    public static MillTask annotationProcessorTask(@NonNull Language language) {
        return switch (language) {
            case JAVA, SCALA -> ANNOTATION_PROCESSORS;
            case KOTLIN -> KOTLIN_SYMBOL_PROCESSORS;
            // The Groovy compiler reads the AST transformations and the visitors from the compile classpath
            case GROOVY -> COMPILE_ONLY_DEPENDENCIES;
            case PYTHON -> throw new IllegalArgumentException("Mill does not support " + language);
        };
    }
}
