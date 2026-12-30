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

import com.fizzed.rocker.RockerOutput;
import io.micronaut.starter.build.Repository;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * The content of a Mill build.
 *
 * @param millVersion The version of Mill
 * @param imports The packages of Mill that the build uses
 * @param versions The versions that the build defines, by the name of the member that holds the version
 * @param mainClass The main class, or {@code null} if there is none
 * @param boms The bills of materials of the application, besides the one of the Micronaut platform
 * @param testBoms The bills of materials that only the tests have
 * @param dependencies The dependencies of the application
 * @param testDependencies The dependencies of the tests
 * @param testModule The type of the Mill module that runs the tests
 * @param repositories The repositories that Mill doesn't use by default
 * @param micronautModule The trait that sets up Micronaut for the language of the application
 * @since 5.3.0
 */
public record MillBuild(@NonNull String millVersion,
                        @NonNull List<String> imports,
                        @NonNull Map<String, String> versions,
                        @Nullable String mainClass,
                        @NonNull List<MillDependency> boms,
                        @NonNull List<MillDependency> testBoms,
                        @NonNull List<MillDependencies> dependencies,
                        @NonNull List<MillDependencies> testDependencies,
                        @NonNull String testModule,
                        @NonNull List<Repository> repositories,
                        @NonNull RockerOutput micronautModule) {
}
