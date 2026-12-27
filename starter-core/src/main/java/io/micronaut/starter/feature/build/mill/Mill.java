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
package io.micronaut.starter.feature.build.mill;

import io.micronaut.context.annotation.Requires;
import io.micronaut.core.util.StringUtils;
import io.micronaut.starter.application.ApplicationType;
import io.micronaut.starter.application.generator.GeneratorContext;
import io.micronaut.starter.build.RepositoryResolver;
import io.micronaut.starter.build.mill.MillBuildCreator;
import io.micronaut.starter.feature.Feature;
import io.micronaut.starter.feature.build.BuildFeature;
import io.micronaut.starter.options.BuildTool;
import io.micronaut.starter.options.Options;
import io.micronaut.starter.rocker.feature.build.mill.templates.buildMill;
import io.micronaut.starter.template.RockerTemplate;
import io.micronaut.starter.template.Template;
import io.micronaut.starter.template.URLTemplate;
import jakarta.inject.Singleton;
import org.jspecify.annotations.NonNull;

import java.util.Set;

/**
 * Generates a <a href="https://mill-build.org">Mill</a> build.
 *
 * @since 5.3.0
 */
@Requires(property = "micronaut.starter.feature.mill.enabled", value = StringUtils.TRUE, defaultValue = StringUtils.TRUE)
@Singleton
public class Mill implements BuildFeature {
    /**
     * The version of Mill, and of the scripts in the resources.
     */
    public static final String MILL_VERSION = "1.4.2";
    public static final String MILL_DOCS_URL = "https://mill-build.org/mill/index.html";

    private static final String MILL_SCRIPT = "mill";
    private static final String MILL_WINDOWS_SCRIPT = "mill.bat";

    protected final MillBuildCreator millBuildCreator;
    protected final RepositoryResolver repositoryResolver;

    public Mill(MillBuildCreator millBuildCreator, RepositoryResolver repositoryResolver) {
        this.millBuildCreator = millBuildCreator;
        this.repositoryResolver = repositoryResolver;
    }

    @Override
    @NonNull
    public String getName() {
        return "mill";
    }

    @Override
    public void apply(GeneratorContext generatorContext) {
        addMillScripts(generatorContext);
        generatorContext.addHelpLink("Mill documentation", MILL_DOCS_URL);
        generatorContext.addTemplate("build", new RockerTemplate(generatorContext.getBuildTool().getBuildFileName(),
                buildMill.template(millBuildCreator.create(generatorContext, repositoryResolver.resolveRepositories(generatorContext)))));
    }

    protected void addMillScripts(GeneratorContext generatorContext) {
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        generatorContext.addTemplate("millScript", new URLTemplate(Template.ROOT, MILL_SCRIPT, classLoader.getResource("mill/" + MILL_SCRIPT), true));
        generatorContext.addTemplate("millWindowsScript", new URLTemplate(Template.ROOT, MILL_WINDOWS_SCRIPT, classLoader.getResource("mill/" + MILL_WINDOWS_SCRIPT), false));
    }

    @Override
    public boolean shouldApply(ApplicationType applicationType, Options options, Set<Feature> selectedFeatures) {
        return supports(options.getBuildTool());
    }

    @Override
    public boolean supports(BuildTool buildTool) {
        return buildTool == BuildTool.MILL;
    }
}
