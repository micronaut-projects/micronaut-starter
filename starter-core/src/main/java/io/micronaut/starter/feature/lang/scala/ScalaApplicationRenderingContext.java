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

import com.fizzed.rocker.RockerOutput;
import io.micronaut.starter.feature.lang.ApplicationRenderingContext;
import io.micronaut.starter.rocker.feature.lang.scala.contextConfigurer;
import org.jspecify.annotations.NonNull;

/**
 * Renders the context configurer of a Scala application.
 *
 * @since 5.3.0
 */
public class ScalaApplicationRenderingContext extends ApplicationRenderingContext {

    public ScalaApplicationRenderingContext(String defaultEnvironment, boolean eagerSingletons) {
        super(defaultEnvironment, eagerSingletons);
    }

    @NonNull
    @Override
    protected RockerOutput getRendered() {
        return contextConfigurer.template(getDefaultEnvironment(), isEagerSingletons()).render();
    }
}
