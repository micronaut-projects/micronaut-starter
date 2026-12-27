/*
 * Copyright 2017-2022 original authors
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
package io.micronaut.starter.feature.other;

import io.micronaut.context.annotation.Requires;
import io.micronaut.starter.feature.JvmPackagingFeature;
import io.micronaut.starter.options.BuildTool;
import io.micronaut.starter.options.BuildToolUtils;
import org.jspecify.annotations.NonNull;
import io.micronaut.core.util.StringUtils;
import io.micronaut.starter.application.ApplicationType;
import io.micronaut.starter.application.generator.GeneratorContext;
import io.micronaut.starter.build.gradle.GradlePlugin;
import io.micronaut.starter.build.sbt.SbtPlugin;
import io.micronaut.starter.feature.DefaultFeature;
import io.micronaut.starter.feature.Feature;
import io.micronaut.starter.feature.build.BuildPluginFeature;
import io.micronaut.starter.options.Options;
import io.micronaut.starter.rocker.feature.build.sbt.templates.sbtAssembly;
import io.micronaut.starter.template.RockerWritable;
import jakarta.inject.Singleton;

import java.util.Set;

/**
 * Adds a shaded JAR feature.
 */
@Requires(property = "micronaut.starter.feature.shade.enabled", value = StringUtils.TRUE, defaultValue = StringUtils.TRUE)
@Singleton
public class ShadePlugin implements DefaultFeature, BuildPluginFeature, JvmPackagingFeature {

    @Override
    public boolean shouldApply(
            ApplicationType applicationType,
            Options options,
            Set<Feature> selectedFeatures) {
        // maybe should not apply if JIB is selected
        return BuildToolUtils.isGradle(options) || options.getBuildTool() == BuildTool.SBT;
    }

    @NonNull
    @Override
    public String getName() {
        return "shade";
    }

    @Override
    public boolean isVisible() {
        return true;
    }

    @Override
    public boolean supports(ApplicationType applicationType) {
        return true;
    }

    @Override
    public String getTitle() {
        return "Fat/Shaded JAR Support";
    }

    @Override
    public String getDescription() {
        return "Adds the ability to build a Fat/Shaded JAR";
    }

    @Override
    public void apply(GeneratorContext generatorContext) {
        if (generatorContext.getBuildTool().isGradle()) {
            generatorContext.addHelpLink("Shadow Gradle Plugin", "https://gradleup.com/shadow/");
            GradlePlugin.Builder builder = GradlePlugin.builder()
                    .id("com.gradleup.shadow")
                    .lookupArtifactId("com.gradleup.shadow.gradle.plugin");

            generatorContext.addBuildPlugin(builder.build());
        } else if (generatorContext.getBuildTool() == BuildTool.SBT) {
            generatorContext.addHelpLink("sbt-assembly", "https://github.com/sbt/sbt-assembly");
            generatorContext.addBuildPlugin(SbtPlugin.of("com.eed3si9n", "sbt-assembly", new RockerWritable(sbtAssembly.template())));
        }
    }
}
