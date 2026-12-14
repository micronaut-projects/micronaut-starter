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
package io.micronaut.starter.build;

import org.jspecify.annotations.NonNull;

/**
 * Google's mirror of Maven Central.
 * @see <a href="https://storage-download.googleapis.com/maven-central/index.html">Google Maven Central mirror</a>
 */
public class GoogleMavenCentral implements Repository {
    @Override
    public @NonNull String getId() {
        return "google-maven-central";
    }

    @Override
    public @NonNull String getUrl() {
        return "https://maven-central.storage-download.googleapis.com/maven2/";
    }
}
