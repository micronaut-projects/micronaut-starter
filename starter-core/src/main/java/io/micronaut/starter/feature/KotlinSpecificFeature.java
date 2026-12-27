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
package io.micronaut.starter.feature;

import io.micronaut.starter.options.BuildTool;
import io.micronaut.starter.options.Language;
import io.micronaut.starter.util.LanguageUtils;

/**
 * A feature that only works with Kotlin specific language.
 *
 * @author Sergio
 * @since 3.7.0
 */
public interface KotlinSpecificFeature extends LanguageSpecificFeature, JvmFeature {

    @Override
    default Language getRequiredLanguage() {
        return Language.KOTLIN;
    }

    @Override
    default boolean supports(BuildTool buildTool) {
        if (buildTool == null) {
            return true;
        }
        return LanguageUtils.supportedLanguages(buildTool).contains(Language.KOTLIN);
    }

    @Override
    default boolean supports(Language language) {
        return LanguageSpecificFeature.super.supports(language);
    }
}
