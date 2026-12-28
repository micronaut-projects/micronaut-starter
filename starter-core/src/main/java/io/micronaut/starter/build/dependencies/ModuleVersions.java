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
package io.micronaut.starter.build.dependencies;

import io.micronaut.core.annotation.Internal;
import org.jspecify.annotations.NonNull;

/**
 * Checks the versions of a module that the features need more than once, for a build that lists the module once.
 *
 * @since 5.3.0
 */
@Internal
public final class ModuleVersions {

    private ModuleVersions() {
    }

    /**
     * @param listed The dependency that the build lists
     * @param leftOut A dependency on the same module that the build leaves out because of it
     * @throws IllegalArgumentException if the dependency that is left out asks for another version
     */
    public static void requireSameVersion(@NonNull Coordinate listed, @NonNull Coordinate leftOut) {
        if (leftOut.getVersion() != null && !leftOut.getVersion().equals(listed.getVersion())) {
            throw new IllegalArgumentException("The features need %s:%s with the version %s and with %s, but the build can only have one of them".formatted(
                    leftOut.getGroupId(),
                    leftOut.getArtifactId(),
                    leftOut.getVersion(),
                    listed.getVersion() == null ? "the version of the Micronaut platform" : "the version " + listed.getVersion()));
        }
    }
}
