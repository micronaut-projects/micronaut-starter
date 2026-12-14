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
package io.micronaut.starter.feature.build;

import io.micronaut.starter.application.ApplicationType;
import io.micronaut.starter.feature.Category;
import io.micronaut.starter.feature.Feature;
import jakarta.inject.Singleton;
import org.jspecify.annotations.NonNull;

/**
 * If selected, the generated build uses {@link io.micronaut.starter.build.GoogleMavenCentral}, Google's mirror of Maven Central, instead of {@link io.micronaut.starter.build.MavenCentral}.
 */
@Singleton
public class GoogleMavenCentralFeature implements Feature {

    public static final String NAME = "google-maven-central";

    @Override
    @NonNull
    public String getName() {
        return NAME;
    }

    @Override
    public String getTitle() {
        return "Google Maven Central Mirror";
    }

    @Override
    public String getDescription() {
        return "Resolves dependencies from Google's mirror of Maven Central instead of Maven Central";
    }

    @Override
    public boolean supports(ApplicationType applicationType) {
        return true;
    }

    @Override
    public String getCategory() {
        return Category.DEV_TOOLS;
    }

    @Override
    public String getThirdPartyDocumentation() {
        return "https://storage-download.googleapis.com/maven-central/index.html";
    }
}
