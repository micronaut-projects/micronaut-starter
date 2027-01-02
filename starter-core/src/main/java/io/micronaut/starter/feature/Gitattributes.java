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
package io.micronaut.starter.feature;

import com.fizzed.rocker.RockerModel;
import io.micronaut.starter.application.ApplicationType;
import io.micronaut.starter.application.generator.GeneratorContext;
import io.micronaut.starter.options.Language;
import io.micronaut.starter.options.Options;
import io.micronaut.starter.rocker.feature.build.gitattributes;
import io.micronaut.starter.template.RockerTemplate;
import io.micronaut.starter.template.Template;
import jakarta.inject.Singleton;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Set;

@Singleton
public class Gitattributes implements DefaultFeature {
    @Override
    public @NonNull String getName() {
        return "gitattributes";
    }

    @Override
    public @Nullable String getDescription() {
        return "generates a .gitattributes file";
    }

    @Override
    public void apply(GeneratorContext generatorContext) {
        addGitAttributes(generatorContext);
    }

    private void addGitAttributes(GeneratorContext generatorContext) {
        generatorContext.addTemplate("gitattributes", new RockerTemplate(Template.ROOT, ".gitattributes", gitAttributes(generatorContext)));
    }

    @SuppressWarnings("java:S1172") // Unused parameter for extension
    protected RockerModel gitAttributes(GeneratorContext generatorContext) {
        return gitattributes.template(generatorContext.getFeatures(), generatorContext.getBuildTool().isGradle());
    }

    @Override
    public boolean isVisible() {
        return false;
    }

    @Override
    public boolean supports(ApplicationType applicationType) {
        return true;
    }

    @Override
    public boolean shouldApply(ApplicationType applicationType, Options options, Set<Feature> selectedFeatures) {
        return options.getBuildTool().isGradle();
    }
}
