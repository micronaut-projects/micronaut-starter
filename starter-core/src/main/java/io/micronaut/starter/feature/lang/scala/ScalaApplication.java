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
package io.micronaut.starter.feature.lang.scala;

import com.fizzed.rocker.RockerModel;
import io.micronaut.context.annotation.Requires;
import io.micronaut.context.env.Environment;
import io.micronaut.core.util.StringUtils;
import io.micronaut.starter.application.ApplicationType;
import io.micronaut.starter.application.generator.GeneratorContext;
import io.micronaut.starter.feature.RequireEagerSingletonInitializationFeature;
import io.micronaut.starter.feature.RequiresDisabledBanner;
import io.micronaut.starter.feature.database.TransactionalNotSupported;
import io.micronaut.starter.feature.function.FunctionFeature;
import io.micronaut.starter.feature.logging.Slf4jJulBridge;
import io.micronaut.starter.rocker.feature.lang.scala.application;
import io.micronaut.starter.rocker.feature.test.template.scalaJunit;
import io.micronaut.starter.template.RockerTemplate;
import jakarta.inject.Singleton;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Generates the main class of a Scala application and a test for it.
 *
 * @since 5.3.0
 */
@Requires(property = "micronaut.starter.feature.scala.application.enabled", value = StringUtils.TRUE, defaultValue = StringUtils.TRUE)
@Singleton
public class ScalaApplication implements ScalaApplicationFeature {

    @Override
    @Nullable
    public String mainClassName(GeneratorContext generatorContext) {
        return generatorContext.getProject().getPackageName() + ".Application";
    }

    @Override
    @NonNull
    public String getName() {
        return "scala-application";
    }

    @Override
    public boolean supports(ApplicationType applicationType) {
        return applicationType != ApplicationType.CLI && applicationType != ApplicationType.FUNCTION;
    }

    @Override
    public void apply(GeneratorContext generatorContext) {
        ScalaApplicationFeature.super.apply(generatorContext);
        if (shouldGenerateApplicationFile(generatorContext)) {
            addApplication(generatorContext);
            addApplicationTest(generatorContext);
        }
    }

    protected boolean shouldGenerateApplicationFile(GeneratorContext generatorContext) {
        return generatorContext.getApplicationType() == ApplicationType.DEFAULT
                || !generatorContext.getFeatures().hasFeature(FunctionFeature.class);
    }

    protected void addApplication(GeneratorContext generatorContext) {
        generatorContext.addTemplate("application", new RockerTemplate(getPath(), application(generatorContext)));
    }

    protected RockerModel application(GeneratorContext generatorContext) {
        String defaultEnvironment = generatorContext.hasConfigurationEnvironment(Environment.DEVELOPMENT) ? Environment.DEVELOPMENT : null;
        boolean eagerInitSingleton = generatorContext.isFeaturePresent(RequireEagerSingletonInitializationFeature.class);
        return application.template(
                generatorContext.getProject(),
                generatorContext.getFeatures(),
                new ScalaApplicationRenderingContext(defaultEnvironment, eagerInitSingleton),
                generatorContext.hasFeature(Slf4jJulBridge.class),
                generatorContext.hasFeature(RequiresDisabledBanner.class)
        );
    }

    protected void addApplicationTest(GeneratorContext generatorContext) {
        String testSourcePath = generatorContext.getTestSourcePath("/{packagePath}/{className}");
        generatorContext.addTemplate("applicationTest", new RockerTemplate(testSourcePath, applicationTest(generatorContext)));
    }

    protected RockerModel applicationTest(GeneratorContext generatorContext) {
        boolean transactional = !generatorContext.getFeatures().hasFeature(TransactionalNotSupported.class);
        return scalaJunit.template(generatorContext.getProject(), transactional);
    }

    protected String getPath() {
        return "src/main/scala/{packagePath}/Application.scala";
    }
}
