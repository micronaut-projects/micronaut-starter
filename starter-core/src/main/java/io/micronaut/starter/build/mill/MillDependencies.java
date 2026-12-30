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

import org.jspecify.annotations.NonNull;

import java.util.List;

/**
 * The dependencies that a task of a Mill module lists.
 *
 * @param task The task
 * @param inherited Whether the task also lists the dependencies that the Micronaut module of the build defines for it
 * @param dependencies The dependencies
 * @since 5.3.0
 */
public record MillDependencies(@NonNull MillTask task, boolean inherited, @NonNull List<MillDependency> dependencies) {

    /**
     * @return The start of the definition of the task, up to the list of the dependencies
     */
    @NonNull
    public String toDefinition() {
        String definition = "def " + task.getTaskName() + " = ";
        return inherited ? definition + "super." + task.getTaskName() + "() ++ " : definition;
    }
}
