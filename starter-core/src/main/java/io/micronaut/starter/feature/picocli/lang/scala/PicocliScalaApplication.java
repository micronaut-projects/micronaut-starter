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
package io.micronaut.starter.feature.picocli.lang.scala;

import io.micronaut.context.annotation.Requires;
import io.micronaut.core.util.StringUtils;
import io.micronaut.starter.application.ApplicationType;
import io.micronaut.starter.application.Project;
import io.micronaut.starter.application.generator.GeneratorContext;
import io.micronaut.starter.feature.lang.scala.ScalaApplicationFeature;
import io.micronaut.starter.rocker.feature.picocli.lang.scala.picocliApplication;
import io.micronaut.starter.template.RockerTemplate;
import jakarta.inject.Singleton;
import org.jspecify.annotations.Nullable;

/**
 * Generates a command line application in Scala.
 *
 * @since 5.3.0
 */
@Requires(property = "micronaut.starter.feature.picocli.scala.application.enabled", value = StringUtils.TRUE, defaultValue = StringUtils.TRUE)
@Singleton
public class PicocliScalaApplication implements ScalaApplicationFeature {

    @Override
    @Nullable
    public String mainClassName(GeneratorContext generatorContext) {
        Project project = generatorContext.getProject();
        return project.getPackageName() + "." + project.getClassName() + "Command";
    }

    @Override
    public String getName() {
        return "picocli-scala-application";
    }

    @Override
    public boolean supports(ApplicationType applicationType) {
        return applicationType == ApplicationType.CLI;
    }

    @Override
    public void apply(GeneratorContext generatorContext) {
        ScalaApplicationFeature.super.apply(generatorContext);
        generatorContext.addTemplate("application", getTemplate(generatorContext.getProject()));
    }

    public RockerTemplate getTemplate(Project project) {
        return new RockerTemplate(getPath(), picocliApplication.template(project));
    }

    protected String getPath() {
        return "src/main/scala/{packagePath}/{className}Command.scala";
    }
}
