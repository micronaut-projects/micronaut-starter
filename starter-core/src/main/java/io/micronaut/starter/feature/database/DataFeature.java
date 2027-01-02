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
package io.micronaut.starter.feature.database;

import io.micronaut.starter.application.ApplicationType;
import io.micronaut.starter.application.generator.GeneratorContext;
import io.micronaut.starter.build.dependencies.Dependency;
import io.micronaut.starter.build.dependencies.MicronautDependencyUtils;
import io.micronaut.starter.build.dependencies.Priority;
import io.micronaut.starter.feature.Category;
import io.micronaut.starter.feature.OneOfFeature;
import io.micronaut.starter.feature.config.ApplicationConfiguration;
import io.micronaut.starter.feature.migration.MigrationFeature;
import io.micronaut.starter.options.BuildTool;

import java.util.LinkedHashMap;
import java.util.Map;

import static io.micronaut.starter.build.dependencies.MicronautDependencyUtils.ARTIFACT_ID_MICRONAUT_DATA_PROCESSOR_ARTIFACT;
import static io.micronaut.starter.build.dependencies.MicronautDependencyUtils.GROUP_ID_MICRONAUT_DATA;

public interface DataFeature extends OneOfFeature {

    String SCHEMA_GENERATE_KEY = "datasources.default.schema-generate";
    String MICRONAUT_DATA_VERSION = "micronaut.data.version";

    @Override
    default Class<?> getFeatureClass() {
        return DataFeature.class;
    }

    default Map<String, Object> getDatasourceConfig(GeneratorContext generatorContext, DatabaseDriverFeature driverFeature) {
        Map<String, Object> conf = new LinkedHashMap<>();
        if (!generatorContext.isFeaturePresent(MigrationFeature.class)) {
            conf.put(SCHEMA_GENERATE_KEY, applicationSchemaGenerate(generatorContext));
        }
        conf.put("datasources.default.dialect", driverFeature.getDataDialect());
        return conf;
    }

    /**
     * The schema generation of the application configuration. {@code pyronaut dev} restarts the application on
     * many source changes, and {@code CREATE_DROP} would drop the development data each time, so Pyronaut projects
     * create missing tables and keep {@code CREATE_DROP} for the tests.
     *
     * @param generatorContext The generator context
     * @return {@code CREATE} for a Pyronaut project, otherwise {@code CREATE_DROP}
     */
    static String applicationSchemaGenerate(GeneratorContext generatorContext) {
        return generatorContext.getBuildTool() == BuildTool.PYRONAUT ? "CREATE" : "CREATE_DROP";
    }

    /**
     * Drops and recreates the schema in the tests of a Pyronaut project, whose application configuration only
     * creates missing tables.
     *
     * @param generatorContext The generator context
     * @param key The schema generation property
     */
    static void addTestSchemaGenerate(GeneratorContext generatorContext, String key) {
        if (generatorContext.getBuildTool() == BuildTool.PYRONAUT
                && !generatorContext.isFeaturePresent(MigrationFeature.class)) {
            generatorContext.getConfiguration("test", ApplicationConfiguration.testConfig()).put(key, "CREATE_DROP");
        }
    }

    static Dependency dataProcessorDependency(BuildTool buildTool) {
        return dataProcessorDependency(buildTool, ARTIFACT_ID_MICRONAUT_DATA_PROCESSOR_ARTIFACT, Priority.MICRONAUT_DATA_PROCESSOR.getOrder());
    }

    static Dependency dataProcessorDependency(BuildTool buildTool, String artifactId, int order) {
        return MicronautDependencyUtils.annotationProcessor(buildTool, GROUP_ID_MICRONAUT_DATA, artifactId, MICRONAUT_DATA_VERSION, true)
                .order(order)
                .build();
    }

    @Override
    default boolean supports(ApplicationType applicationType) {
        return true;
    }

    @Override
    default String getCategory() {
        return Category.DATABASE;
    }
}
