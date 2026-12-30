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

import io.micronaut.starter.options.BuildTool;
import io.micronaut.starter.options.BuildToolUtils;

/**
 * A feature that needs the Micronaut plugin of the build tool, which doesn't exist for Mill.
 *
 * @see BuildToolUtils#hasMicronautPlugin(BuildTool)
 * @since 5.3.0
 */
public interface RequiresMicronautPlugin extends Feature {

    @Override
    default boolean supports(BuildTool buildTool) {
        return BuildToolUtils.hasMicronautPlugin(buildTool);
    }
}
